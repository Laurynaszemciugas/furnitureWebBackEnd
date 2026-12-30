package com.example.jwt_demo.service.Order;

import com.example.jwt_demo.Common.ActionMaker;
import com.example.jwt_demo.Common.ConvertImages;
import com.example.jwt_demo.Common.DatabaseChecks;
import com.example.jwt_demo.Common.ErrorResponse;
import com.example.jwt_demo.Common.OrderAcceptance.OrderAcceptingModels;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Entity.EmployeeJoin.OrderEmployees;
import com.example.jwt_demo.Entity.OrderJoin.OrderProducts;
import com.example.jwt_demo.Entity.ProductJoin.ProductFinishSteps;
import com.example.jwt_demo.Enums.*;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.repository.*;
import com.example.jwt_demo.security.CustomUserDetails;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.bind.annotation.RequestBody;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class OrderSavedService {

    @Autowired
    DatabaseChecks databaseChecks;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    OrderAcceptingModels orderAcceptingModels;

    @Autowired
    ActionMaker actionMaker;

    @Autowired
    ConvertImages convertImages;

    @Autowired
    CustomProductRepository customProductRepository;


    @Autowired
    CopyOrder copyOrder;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    UserOrderRepository clientOrderRepository;

    // save modified order
    @SneakyThrows
    public ResponseEntity<ErrorResponse> saveModifiedOrder(Orders order, CustomUserDetails user){

        double totalPrice = 0.0;



        for(var s : order.getProductsData()){
            System.out.println(s);
        }


        Orders sameExistingOrder = orderRepository.findById(order.getId()).orElseThrow();
        Orders nonModified = copyOrder.copyOrder(sameExistingOrder);


        // checks if order is valid
        if(order.getBillingAddress().isEmpty() || order.getBillingAddress() == null){
            throw  new ValidationException("Address is required", Warnings.ERROR);
        }
        sameExistingOrder.setBillingAddress(order.getBillingAddress());



        // order changed statuses logic
        // =================================
        OrderStatus newStatus = order.getOrderStatus();

        OrderStatus oldStatus = sameExistingOrder.getOrderStatus();

        String message = "";
        if(newStatus != oldStatus) {
            boolean canContinue = true;
            if(newStatus.equals(OrderStatus.Pending) && oldStatus.equals(OrderStatus.In_Progress)){
                canContinue = false;
            }
            else if(newStatus.equals(OrderStatus.In_Progress) && oldStatus.equals(OrderStatus.Pending)){
                canContinue = false;
            }

                boolean used = false;

                if(canContinue) {
                    // retake the reserve and stock
                    if ((newStatus.equals(OrderStatus.Pending) || newStatus.equals(OrderStatus.In_Progress)) && oldStatus.equals(OrderStatus.CANCELLED)) {
                        sameExistingOrder.setFinished(null);
                        databaseChecks.addRemoveChangeReserveStock(order.getId(), true, true);
                        message = "Stock was deducted from materials and reserve added";
                        used = true;
                    }
                    // remove the reserve
                    if(!used) {
                        if ((oldStatus.equals(OrderStatus.Pending) || oldStatus.equals(OrderStatus.In_Progress)) && newStatus.equals(OrderStatus.Finished)) {
                            sameExistingOrder.setFinished(LocalDateTime.now());
                            databaseChecks.addRemoveChangeReserveStock(order.getId(), false, false);
                            message = "Reserve for [" + order.getId() + "] was removed";
                            used = true;
                        }
                    }
                    // remove the reserve and return the material stock back
                    if(!used) {
                        if ((oldStatus.equals(OrderStatus.Pending) || oldStatus.equals(OrderStatus.In_Progress)) && newStatus.equals(OrderStatus.CANCELLED)) {
                            sameExistingOrder.setFinished(null);
                            databaseChecks.addRemoveChangeReserveStock(order.getId(), true, false);
                            message = "Stock was returned and the reserve was removed";
                        }
                    }
                }
        }
        // =================================



        for (var existingProduct : new ArrayList<>(sameExistingOrder.getProductsData())) {



            if(existingProduct.getProductMultiple() != null && existingProduct.getProduct() != null){
                System.out.println("MULTIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIII");

                Long existingProductId = existingProduct.getProductMultiple().getId();

                boolean stillExists = order.getProductsData().stream()
                        .anyMatch(newProduct ->
                                newProduct.getProductMultiple() != null && newProduct.getProductMultiple().getId().equals(existingProductId)
                        );

                if (!stillExists) {
                    existingProduct.setOrder(null);
                    System.out.println("removable objectt multi");
                    System.out.println(existingProduct.getProduct().getProductName());
                    sameExistingOrder.getProductsData().remove(existingProduct);
                }

            }
            if(existingProduct.getProductMultiple() == null && existingProduct.getProduct() != null){
                System.out.println("NORMALLLLLLLLLLLLLLLLLLLLLLLLLLLLLL");

                Long existingProductId = existingProduct.getProduct().getId();
                boolean stillExists;
                try {
                    stillExists = order.getProductsData().stream()
                            .anyMatch(newProduct ->
                                    newProduct.getProduct().getId().equals(existingProductId)
                            );
                } catch (NullPointerException e) {
                    stillExists = false;
                }
                if (!stillExists) {
                    existingProduct.setOrder(null);
                    System.out.println("removable objectt");
                    System.out.println(existingProduct.getProduct().getProductName());
                    sameExistingOrder.getProductsData().remove(existingProduct);
                }


            }
            if(existingProduct.getProductMultiple() == null && existingProduct.getProduct() == null) {

                System.out.println("CUSTOMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMM");

                Long existingProductId = existingProduct.getCustomProduct().getId();
                boolean stillExists;
                try {
                    stillExists = order.getProductsData().stream()
                            .anyMatch(newProduct ->
                                    newProduct.getCustomProduct().getId().equals(existingProductId)
                            );
                } catch (NullPointerException e) {
                    stillExists = false;
                }
                if (!stillExists) {
                    existingProduct.setOrder(null);
                    System.out.println("removable objectt");
                    sameExistingOrder.getProductsData().remove(existingProduct);
                }
            }


        }

        System.out.println("==========================================================");


        System.out.println("1");
        List<OrderProducts> products = sameExistingOrder.getProductsData();
        System.out.println("2");

        for(var s : order.getProductsData()) {
            System.out.println("3");

            if(s.getProductMultiple() != null){

                System.out.println("MULTIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIIII");



                ProductMultiple productMultiple = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();

                Product product = productRepository.findById(productMultiple.getProduct().getId()).orElseThrow(()-> new ValidationException("Product not found", Warnings.ERROR));;


                if (s.getAmountOfProduct() <= 0 || s.getAmountOfProduct() >= 100) {
                    throw  new ValidationException("Product quantity can only be from 1 to 99", Warnings.ERROR);
                }

                Long productId = s.getProductMultiple().getId();
                ProductMultiple existingProduct = multipleProductRepository.findById(productId).orElseThrow();

                totalPrice += existingProduct.getPrice() * s.getAmountOfProduct();


                OrderProducts orderProducts = products.stream()
                        .filter(p -> p.getProductMultiple() != null
                                && p.getProductMultiple().getId().equals(productId))
                        .findFirst()
                        .orElse(null);



                if(orderProducts != null){

                    orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                    orderProducts.setProduct(product);
                    orderProducts.setCost(
                            orderAcceptingModels.productCost(
                                    productId,
                                    true
                            )
                    );
                }

                else{
                    orderProducts = new OrderProducts();
                    orderProducts.setProductMultiple(existingProduct);
                    orderProducts.setProduct(product);
                    orderProducts.setOrder(sameExistingOrder);
                    orderProducts.setCost(orderAcceptingModels.productCost(s.getProductMultiple().getId(),true));
                    orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                    products.add(orderProducts);
                }

            }

            if(s.getProductMultiple() == null && s.getProduct() != null){

                System.out.println("NORMALLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLLL");

                if (s.getAmountOfProduct() <= 0 || s.getAmountOfProduct() >= 100) {
                    throw  new ValidationException("Product quantity can only be from 1 to 99", Warnings.ERROR);
                }

                Long productId = s.getProduct().getId();
                Product existingProduct = productRepository.findById(productId).orElseThrow();

                totalPrice += existingProduct.getPrice() * s.getAmountOfProduct();


                OrderProducts orderProducts = products.stream()
                        .filter(p ->  p.getProduct()!=null && p.getProduct().getId().equals(productId))
                        .findFirst()
                        .orElse(null);


                if(orderProducts != null){
                    orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                    orderProducts.setCost(
                            orderAcceptingModels.productCost(
                                    productId,
                                    false
                            )
                    );
                }

                else{
                    orderProducts = new OrderProducts();
                    orderProducts.setProduct(existingProduct);
                    orderProducts.setOrder(sameExistingOrder);
                    orderProducts.setCost(orderAcceptingModels.productCost(s.getProduct().getId(),false));
                    orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                    products.add(orderProducts);


                }

            }

            if(s.getCustomProduct() != null){

                System.out.println("CUSTOMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMMM");


                if (s.getAmountOfProduct() <= 0 || s.getAmountOfProduct() >= 100) {
                    throw  new ValidationException("Product quantity can only be from 1 to 99", Warnings.ERROR);
                }

                System.out.println("nnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnnn");
                CustomProduct customProduct = s.getCustomProduct();
                System.out.println(customProduct.getProductName());


                if(customProduct.getId() != null){
                    System.out.println("CUSTOM PRODUCT EXISTS");
                }

                if (customProduct == null) {
                    throw new ValidationException("Custom product is missing", Warnings.ERROR);
                }

                totalPrice += customProduct.getPrice() * s.getAmountOfProduct();


                OrderProducts orderProducts = products.stream()
                        .filter(p -> p.getCustomProduct() != null
                                && p.getCustomProduct().getUuid().equals(
                                s.getCustomProduct().getUuid()
                        ))
                        .findFirst()
                        .orElse(null);


                if (orderProducts == null) {
                    orderProducts = new OrderProducts();
                    orderProducts.setOrder(sameExistingOrder);
                    products.add(orderProducts);
                }

                    customProduct.setUser(sameExistingOrder.getUser());

                    // Set CustomProduct reference on images
                    if (customProduct.getImages() != null) {
                        for (ProductImageData image : customProduct.getImages()) {
                            image.setCustomProduct(customProduct);
                            image.setImageUrl(convertImages.saveImage(image.getImageData(),image.getImageUrl()));
                            image.setImageData(null);
                            image.setUser(sameExistingOrder.getUser());
                        }
                    }

                    // Set CustomProduct reference on materials
                    if (customProduct.getMaterials() != null) {
                        for (var material : customProduct.getMaterials()) {
                            material.setCustomProduct(customProduct);
                            material.setUser(sameExistingOrder.getUser());
                        }
                    }





                    // Set CustomProduct reference on finish steps
//                    if (customProduct.getProductFinishSteps() != null) {
//                        for (ProductFinishSteps step : customProduct.getProductFinishSteps()) {
//                            step.setCustomProduct(customProduct);
//                        }
//                    }


                // set uuid to the steps
              // Preserve existing finish step UUIDs
                if (customProduct.getProductFinishSteps() != null) {

                    // Custom product exists
                    if (customProduct.getId() != null) {

                        CustomProduct existingCustomProduct = customProductRepository.findById(customProduct.getId()).orElseThrow();

                        for (var newStep : customProduct.getProductFinishSteps()) {

                            newStep.setCustomProduct(customProduct);

                            if (newStep.getId() != null) {

                                ProductFinishSteps existingStep =
                                        existingCustomProduct.getProductFinishSteps()
                                                .stream()
                                                .filter(oldStep ->
                                                        oldStep.getId().equals(newStep.getId()))
                                                .findFirst()
                                                .orElse(null);

                                if (existingStep != null) {
                                    newStep.setUuId(existingStep.getUuId());
                                }
                            }

                            // Generate UUID only for genuinely new steps
                            if (newStep.getUuId() == null) {
                                newStep.setUuId(UUID.randomUUID().toString());
                            }
                        }
                    }
                    else {
                        for (var step : customProduct.getProductFinishSteps()) {
                            step.setCustomProduct(customProduct);

                            if (step.getUuId() == null) {
                                step.setUuId(UUID.randomUUID().toString());
                            }
                        }
                    }

                }

                customProduct = customProductRepository.save(customProduct);



                    // Set OrderProducts
                    orderProducts.setCustomProduct(customProduct);
                    orderProducts.setProduct(null);
                    orderProducts.setProductMultiple(null);
                    orderProducts.setOrder(sameExistingOrder);
                    orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                    orderProducts.setCost(s.getAmountOfProduct() * customProduct.getPrice());



            }


        }






        if(order.getEmployees().isEmpty() || order.getEmployees() == null){
            throw  new ValidationException("Existing order cannot be without employees ", Warnings.ERROR);
        }

        sameExistingOrder.getEmployees().clear();
        for(var s : order.getEmployees()){
            Long employeeId = s.getEmployee().getId();



            Employee existingEmployee = employeeRepository.findById(employeeId).orElseThrow();


            OrderEmployees orderEmployees = new OrderEmployees();
            orderEmployees.setOrder(sameExistingOrder);
            orderEmployees.setEmployee(existingEmployee);

            sameExistingOrder.getEmployees().add(orderEmployees);

        }






        sameExistingOrder.setTotalPrice(totalPrice);
        sameExistingOrder.setOrderNote(order.getOrderNote());
        sameExistingOrder.setOrderStatus(order.getOrderStatus());
        sameExistingOrder.setEstimatedDueDate(order.getEstimatedDueDate());
        sameExistingOrder.setPayMethod(order.getPayMethod());
        sameExistingOrder.setPayStatus(order.getPayStatus());




        databaseChecks.calculateMaterialsStock(order.getId());
        databaseChecks.checkModifiedOrders(sameExistingOrder.getId(),nonModified);
        databaseChecks.checkOrderSteps(sameExistingOrder.getId(),nonModified);
        databaseChecks.calculateProductsStock(null,false);
        orderRepository.incrementProductsFinished(order.getId());

        orderRepository.saveAndFlush(sameExistingOrder);



        actionMaker.makeAction(String.format("ORD-%d %s",order.getId(), "was modified and saved successfully ") + message,user.getId(),null, ActionTrackerEnum.USER, ActionDesciptionEnum.Order_Updated);


        return ResponseEntity.ok(new ErrorResponse(String.format("ORD-%d %s",order.getId(), "was modified and saved successfully " +  message),Warnings.OK));
    }



    public ResponseEntity<ErrorResponse> saveOrder(@RequestBody Orders order, CustomUserDetails userData){


        User user = null;




        if(userData == null || userData.getRole().equals(Role.USER) || userData.getRole().equals(Role.EMPLOYEE)){

            Product product = new Product();
            ProductMultiple productMultiple =  new ProductMultiple();



            for(var s : order.getProductsData()){
                if(s.getProduct() == null){
                    productMultiple = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();
                    user = userRepository.findById(productMultiple.getUser().getId()).orElseThrow();
                    break;
                }
                else{
                    product = productRepository.findById(s.getProduct().getId()).orElseThrow();
                    user = userRepository.findById(product.getUser().getId()).orElseThrow();
                    break;
                }
            }

                     Orders newOrder = orderAcceptingModels.saveNewOrder(order,user,Role.USER);

            if(userData != null){

                User buyer = userRepository.findById(userData.getId()).orElseThrow();
                UserOrders userOrders = new UserOrders();
                userOrders.setOrders(newOrder);
                userOrders.setUser(buyer);

                clientOrderRepository.save(userOrders);



            }


        }
        else if (userData.getRole().equals(Role.ADMIN)){


            user = userRepository.findById(userData.getId()).orElseThrow();

            OrderProcessing orderProcessing = user.getUserSettingsList().getOrderProcessing();


            switch (orderProcessing){
                case FIRST_COME_FIRST_SERVE -> {
                    orderAcceptingModels.saveNewOrder(order,user,Role.ADMIN);
                }
                case MAXIMIZE_ORDER -> {
                    Orders saveOrder = orderAcceptingModels.putInfoIntoNewOrder(order,user);
                    orderRepository.save(saveOrder);
                }

            }


        }

//        orderRepository.incrementProductsFinished(order.getId());

        return ResponseEntity.ok(new ErrorResponse(String.format("Order created",order.getId()),Warnings.OK));

    }


}
