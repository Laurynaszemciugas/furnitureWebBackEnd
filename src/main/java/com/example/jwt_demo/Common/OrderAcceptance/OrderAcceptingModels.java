package com.example.jwt_demo.Common.OrderAcceptance;

import com.example.jwt_demo.Common.*;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Entity.EmployeeJoin.OrderEmployees;
import com.example.jwt_demo.Entity.OrderJoin.OrderProducts;
import com.example.jwt_demo.Entity.OrderJoin.OrderStepsToComplete;
import com.example.jwt_demo.Entity.ProductJoin.ProductFinishSteps;
import com.example.jwt_demo.Enums.*;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.repository.*;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;

@Service
public class OrderAcceptingModels {

    @Autowired
    DatabaseChecks databaseChecks;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    CustomProductRepository customProductRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ConvertImages convertImages;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    ActionMaker actionMaker;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    ProvidedDataChecker providedDataChecker;

    @Autowired
    OrderProductsRepository orderProductsRepository;

    @Autowired
    Logic logic;

    Map<Long,Integer> countTheTimesAccordingToUser = new HashMap<>();



    // ===============================================================
    // First come first serve algorithm
    // ===============================================================

    public ResponseEntity<ErrorResponse> saveNewOrder(Orders order, User whoMakesThisOrder){

        Orders newOrder = putInfoIntoNewOrder(order,whoMakesThisOrder);


        // get creator which is admin in this case
        User creator = userRepository.findById(whoMakesThisOrder.getId()).orElseThrow();
        // if buyer not found then system cant pinpoint to whom it is needed not big deal it will be null
        User buyer = userRepository.findByGmail(order.getOrderCreatedByGmail());
        newOrder.setUser(creator);
        newOrder.setOrderPlacedBy(buyer);
        if(buyer == null){
            int times = 1;
            if (!countTheTimesAccordingToUser.isEmpty() && countTheTimesAccordingToUser.get(newOrder.getId()).equals(1)) {
                countTheTimesAccordingToUser.remove(newOrder.getId());

                orderRepository.save(newOrder);
                databaseChecks.calculateMaterialsStock(newOrder.getId());
                databaseChecks.addReserveFromCreatedOrder(newOrder.getId());
                databaseChecks.calculateProductsStock(null, false);


                return ResponseEntity.ok(new ErrorResponse(String.format("Order [ORD-%d] was created successfully", newOrder.getId()), Warnings.OK));
            }
            countTheTimesAccordingToUser.put(newOrder.getId(),times);
            throw new ValidationException(order.getOrderCreatedByGmail() + " is not found this is not necessary (PRESS AGAIN TO CONFIRM) ", Warnings.WARNING);
        }












        actionMaker.makeAction(String.format("Order [ORD-%d] was created successfully",newOrder.getId()),whoMakesThisOrder.getId(),null, ActionTrackerEnum.USER, ActionDesciptionEnum.Order_Created);


        return ResponseEntity.ok(new ErrorResponse(String.format("Order [ORD-%d] was created successfully and awaiting further actions",newOrder.getId()),Warnings.OK));
    }










    // ===============================================================
    // accept as many orders algorithm
    // ===============================================================
    @Transactional
    public void acceptOrdersAsManyAsPossible( List<Orders> newOrders, List<Materials> allMaterials) {


        List<Long> acceptedOrders = new ArrayList<>();
        List<Long> bannedOrders = new ArrayList<>();



        boolean stillPossible = true;

        while (stillPossible) {


            System.out.println("");
            System.out.println("");
            System.out.println("");


            List<MostOrders> orderCalculation = new ArrayList<>();


            for (var orders : newOrders) {

                Long orderId = orders.getId();
                Double percentageNeeded = 0.0;


                //skip banned orders
                boolean skip = bannedOrders.contains(orderId);

                if (skip) {
                    continue;
                }


                for (var productData : orders.getProductsData()) {


                    if(productData.getProductMultiple()!=null){

                        System.out.println("Found Multiiiiiiiiiiiiiiiiiiii");


                        ProductMultiple product = multipleProductRepository.findById(productData.getProductMultiple().getId()).orElseThrow();

                        Long productAmountNeeded = productData.getAmountOfProduct();


                        if(product.isStockCalculatedManually()){

                            Long stock = product.getStockQuantity();

                            if (productAmountNeeded >= stock) {
                                bannedOrders.add(orderId);
                                break;
                            }
                            else {
                                percentageNeeded += ((double) productAmountNeeded / (double) stock) * 100;
                            }

                            orderCalculation.add(new MostOrders(orders, percentageNeeded));

                            continue;
                        }

                        for (var materials : product.getMaterials()) {

                            Long materialId = materials.getMaterials().getId();

                            Long materialNeeded = materials.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;

                            for (var s : allMaterials) {
                                if (s.getId().equals(materialId)) {

                                    Long availableMaterial = s.getInStock();

                                    // remove the order if its taking more or equal items
                                    if (totalMaterialNeeded >= availableMaterial) {
                                        bannedOrders.add(orderId);
                                        break;
                                    } else {

                                        System.out.println(orderId);
                                        System.out.println("Material " + materials.getMaterials().getMaterialName());
                                        System.out.println("Total material neeeded " + totalMaterialNeeded);
                                        System.out.println("Total material exists " + availableMaterial);
                                        System.out.println("Percentage taken " + ((double) totalMaterialNeeded / (double) availableMaterial) * 100);
                                        System.out.println("---------------------------------------------");

                                        percentageNeeded += ((double) totalMaterialNeeded / (double) availableMaterial) * 100;
                                    }

                                }
                            }


                        }

                        orderCalculation.add(new MostOrders(orders, percentageNeeded));


                    }
                    if(productData.getProductMultiple() == null && productData.getProduct() !=null){

                        System.out.println("Found normalllll");


                        Product product = productRepository.findById(productData.getProduct().getId()).orElseThrow();

                        Long productAmountNeeded = productData.getAmountOfProduct();


                        if(product.isStockCalculatedManually()){

                            Long stock = product.getStockQuantity();

                            if (productAmountNeeded >= stock) {
                                bannedOrders.add(orderId);
                                break;
                            }
                            else {
                                percentageNeeded += ((double) productAmountNeeded / (double) stock) * 100;
                            }

                            orderCalculation.add(new MostOrders(orders, percentageNeeded));

                            continue;
                        }

                        for (var materials : product.getMaterials()) {

                            Long materialId = materials.getMaterials().getId();

                            Long materialNeeded = materials.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;

                            for (var s : allMaterials) {
                                if (s.getId().equals(materialId)) {

                                    Long availableMaterial = s.getInStock();

                                    // remove the order if its taking more or equal items
                                    if (totalMaterialNeeded >= availableMaterial) {
                                        bannedOrders.add(orderId);
                                        break;
                                    } else {

                                        System.out.println(orderId);
                                        System.out.println("Material " + materials.getMaterials().getMaterialName());
                                        System.out.println("Total material neeeded " + totalMaterialNeeded);
                                        System.out.println("Total material exists " + availableMaterial);
                                        System.out.println("Percentage taken " + ((double) totalMaterialNeeded / (double) availableMaterial) * 100);
                                        System.out.println("---------------------------------------------");

                                        percentageNeeded += ((double) totalMaterialNeeded / (double) availableMaterial) * 100;
                                    }

                                }
                            }


                        }

                        orderCalculation.add(new MostOrders(orders, percentageNeeded));

                    }


                    if(productData.getCustomProduct() != null){

                        System.out.println("Found custom");


                        CustomProduct product = customProductRepository.findById(productData.getCustomProduct().getId()).orElseThrow();

                        Long productAmountNeeded = productData.getAmountOfProduct();


                        for (var materials : product.getMaterials()) {

                            Long materialId = materials.getMaterials().getId();

                            Long materialNeeded = materials.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;

                            for (var s : allMaterials) {
                                if (s.getId().equals(materialId)) {

                                    Long availableMaterial = s.getInStock();

                                    // remove the order if its taking more or equal items
                                    if (totalMaterialNeeded >= availableMaterial) {
                                        bannedOrders.add(orderId);
                                        break;
                                    } else {

                                        System.out.println(orderId);
                                        System.out.println("Material " + materials.getMaterials().getMaterialName());
                                        System.out.println("Total material neeeded " + totalMaterialNeeded);
                                        System.out.println("Total material exists " + availableMaterial);
                                        System.out.println("Percentage taken " + ((double) totalMaterialNeeded / (double) availableMaterial) * 100);
                                        System.out.println("---------------------------------------------");

                                        percentageNeeded += ((double) totalMaterialNeeded / (double) availableMaterial) * 100;
                                    }

                                }
                            }


                        }

                        orderCalculation.add(new MostOrders(orders, percentageNeeded));

                    }

                }

            }


            System.out.println("===========Totals================================");
            System.out.println("===========Totals================================");
            System.out.println("===========Totals================================");

            orderCalculation.sort(Comparator.comparing(MostOrders::getPercentage));


            for (var s : orderCalculation) {
                System.out.println(s.getOrders().getId());
                System.out.println(s.getPercentage());
            }


            MostOrders acceptedOrder;

            try {
                acceptedOrder = orderCalculation.get(0);
            } catch (Exception e) {

                System.out.println("No more orders present");

                break;
            }

            boolean canOrderBeAccepted = true;

            for (var productData : acceptedOrder.getOrders().getProductsData()) {

                if(productData.getProductMultiple() != null){

                    ProductMultiple product = multipleProductRepository.findById(productData.getProductMultiple().getId()).orElseThrow();

                    Long productAmountNeeded = productData.getAmountOfProduct();


                    if (product.isStockCalculatedManually()) {
                        Long stock = product.getStockQuantity();

                        Long newStock = stock - productAmountNeeded;

                        if (newStock < 0) {

                            canOrderBeAccepted = false;

                        }

                    } else {
                        for (var material : product.getMaterials()) {


                            Materials inTheDb = new Materials();

                            for (var materialInDb : allMaterials) {
                                if (material.getMaterials().getId().equals(materialInDb.getId())) {
                                    inTheDb = materialInDb;
                                }
                            }

                            Long materialNeeded = material.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;


                            Long materialStock = inTheDb.getInStock();

                            Long newStock = materialStock - totalMaterialNeeded;

                            if (newStock < 0) {

                                canOrderBeAccepted = false;

                            }
                            logic.materialMovementTracker(productData.getOrder().getUser().getId(),productData.getOrder().getId(), material.getMaterials().getId(),materialStock,newStock);
                        }
                    }

                }
                if(productData.getProductMultiple() == null && productData.getProduct() != null) {

                    Product product = productRepository.findById(productData.getProduct().getId()).orElseThrow();

                    Long productAmountNeeded = productData.getAmountOfProduct();


                    if (product.isStockCalculatedManually()) {
                        Long stock = product.getStockQuantity();

                        Long newStock = stock - productAmountNeeded;

                        if (newStock < 0) {

                            canOrderBeAccepted = false;

                        }

                    } else {
                        for (var material : product.getMaterials()) {


                            Materials inTheDb = new Materials();

                            for (var materialInDb : allMaterials) {
                                if (material.getMaterials().getId().equals(materialInDb.getId())) {
                                    inTheDb = materialInDb;
                                }
                            }

                            Long materialNeeded = material.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;


                            Long materialStock = inTheDb.getInStock();

                            Long newStock = materialStock - totalMaterialNeeded;

                            if (newStock < 0) {

                                canOrderBeAccepted = false;

                            }

                            logic.materialMovementTracker(productData.getOrder().getUser().getId(),productData.getOrder().getId(), material.getMaterials().getId(),materialStock,newStock);

                        }
                    }
                }

                if(productData.getCustomProduct() != null){

                    CustomProduct product = customProductRepository.findById(productData.getCustomProduct().getId()).orElseThrow();

                    Long productAmountNeeded = productData.getAmountOfProduct();


                        for (var material : product.getMaterials()) {


                            Materials inTheDb = new Materials();

                            for (var materialInDb : allMaterials) {
                                if (material.getMaterials().getId().equals(materialInDb.getId())) {
                                    inTheDb = materialInDb;
                                }
                            }

                            Long materialNeeded = material.getAmountUsed();

                            Long totalMaterialNeeded = productAmountNeeded * materialNeeded;


                            Long materialStock = inTheDb.getInStock();

                            Long newStock = materialStock - totalMaterialNeeded;

                            if (newStock < 0) {

                                canOrderBeAccepted = false;

                            }

                            logic.materialMovementTracker(productData.getOrder().getUser().getId(),productData.getOrder().getId(), material.getMaterials().getId(),materialStock,newStock);
                        }




                }



            }

            if (canOrderBeAccepted) {
                acceptedOrders.add(acceptedOrder.getOrders().getId());
                bannedOrders.add(acceptedOrder.getOrders().getId());
            } else {
                Orders order = orderRepository.findById(acceptedOrder.getOrders().getId()).orElseThrow();
                order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                orderRepository.save(order);
                bannedOrders.add(acceptedOrder.getOrders().getId());
            }




        }

        System.out.println("===========Acepting order one smalest and recount================================");


        System.out.println(acceptedOrders.size());

        for (var accepted : acceptedOrders) {
            System.out.println(accepted);
        }

        for (var accepted : acceptedOrders) {
            System.out.println(accepted);

            Orders order = orderRepository.findById(accepted).orElseThrow();
            order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);


            for (OrderProducts orderProduct : order.getProductsData()) {

                if (orderProduct.getOrderSteps() == null ||
                        orderProduct.getOrderSteps().isEmpty()) {


                    System.out.println("NOT STEPS ARE AVAILABLE FOR THIS");

                    addStepsToOrder(order);

                }
            }


                System.out.println("111111111111111111111111111111111111111111111111111111111111111111111");
                orderRepository.save(order);
                System.out.println("222222222222222222222222222222222222222222222222222222222222");
                databaseChecks.calculateMaterialsStock(order.getId());
                System.out.println("333333333333333333333333333333333333333333333333333333333333");
                databaseChecks.addReserveFromCreatedOrder(order.getId());
                System.out.println("44444444444444444444444444444444444444444444");
                databaseChecks.calculateProductsStock(null, false);
                System.out.println("54555555555555555555555555555555555555555555555555555");

                logic.addNewNotification("No_picture.png",
                        String.format("Order [%d]", order.getId()),
                        "Order was accepted and order status was change to", "Awaiting order",
                        NotificationTypes.ORDER,
                        order.getId(),
                        null,
                        order.getUser().getId());


            }


    }


    // ===============================================================
    // Create order bones of it
    // ===============================================================

    public Orders putInfoIntoNewOrder(Orders order, User whoMakesThisOrder){


        // checks if there is any null or is empty values
        providedDataChecker.checkEmptyValue(order, Orders.class);

        Orders newOrder = new Orders();

        newOrder.setUserNote(order.getUserNote());
        newOrder.setOrderStatus(OrderStatus.NEW);
        newOrder.setActiveInactive(ActiveInactive.ACTIVE);
        newOrder.setPayMethod(order.getPayMethod());
        newOrder.setPayStatus(order.getPayStatus());
        newOrder.setBillingAddress(order.getBillingAddress());
        newOrder.setPhoneNumber(order.getPhoneNumber());
        newOrder.setEstimatedDueDate(order.getEstimatedDueDate());
        newOrder.setOrderCreatedByGmail(order.getOrderCreatedByGmail());
        newOrder.setOrderCreatedByName(order.getOrderCreatedByName());
        newOrder.setCreatedDate(LocalDate.now());
        newOrder.setUser(userRepository.findById(whoMakesThisOrder.getId()).orElseThrow());



        if(order.getProductsData() == null || order.getProductsData().isEmpty()){
            throw new ValidationException("No products are added please add products to continue", Warnings.ERROR);
        }
        else{

            Double totalPrice = 0.0;



            for(var s : order.getProductsData()){




                if(s.getCustomProduct() != null){

                    CustomProduct customProduct = s.getCustomProduct();
                    customProduct.setUser(newOrder.getUser());



                    totalPrice += s.getAmountOfProduct() * s.getCustomProduct().getPrice();

                }

                if(s.getProduct() != null){
                    Product product = productRepository.findById(s.getProduct().getId()).orElseThrow();
                    totalPrice+= s.getAmountOfProduct()* product.getPrice();
                }
                if(s.getProductMultiple() != null){
                    ProductMultiple product = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();
                    totalPrice+= s.getAmountOfProduct()* product.getPrice();
                }





            }
            newOrder.setTotalPrice(totalPrice);


        }







//        if(order.getEmployees() == null || order.getEmployees().isEmpty()){
//            throw new ValidationException("No employees are selected", Warnings.ERROR);
//        }
        if(order.getEmployees() != null) {
            List<OrderEmployees> employees = new ArrayList<>();
            for (var s : order.getEmployees()) {

                if (s.getEmployee().getId() == null) {
                    throw new ValidationException("Employee doesnt have an id", Warnings.FATAL_ERROR);
                }
                Employee employee = employeeRepository.findById(s.getEmployee().getId()).orElseThrow(() -> new ValidationException("Employee not found", Warnings.ERROR));

                OrderEmployees orderEmployees = new OrderEmployees();
                orderEmployees.setEmployee(employee);
                orderEmployees.setOrder(newOrder);


                employees.add(orderEmployees);
            }
            newOrder.setEmployees(employees);
        }

        // steps



        newOrder.setProductsData(orderProductDataFiller(order,newOrder,true));


        return newOrder;

    }


    // ===============================================================
    // Create steps always add package at the end
    // ===============================================================

    @Transactional
    public void addStepsToOrder(Orders order) {

        for (OrderProducts orderProduct : order.getProductsData()) {

            if (orderProduct.getOrderSteps() != null
                    && !orderProduct.getOrderSteps().isEmpty()) {
                continue;
            }

            Product product;
            ProductMultiple productMultiple = orderProduct.getProductMultiple();

            if (productMultiple != null) {

                product = productMultiple.getProduct();

            } else {

                product = orderProduct.getProduct();
            }

            if (product == null) {
                throw new ValidationException(
                        "Product not found for order product",
                        Warnings.ERROR
                );
            }

            if (orderProduct.getOrderSteps() == null) {
                orderProduct.setOrderSteps(new ArrayList<>());
            }

            List<OrderStepsToComplete> orderSteps = orderProduct.getOrderSteps();

            if (product.isStockCalculatedManually()) {
                addPackageStep(orderProduct, orderSteps);
                continue;
            }

            List<ProductFinishSteps> productSteps = product.getSteps();

            if (productSteps == null || productSteps.isEmpty()) {
                addPackageStep(orderProduct, orderSteps);
                continue;
            }

            for (ProductFinishSteps step : productSteps) {

                OrderStepsToComplete orderStep = new OrderStepsToComplete();

                orderStep.setProductFinishStepStatus(
                        ProductFinishStepStatus.NOT_STARTED
                );

                orderStep.setStepsNeeded(
                        orderProduct.getAmountOfProduct()
                );

                orderStep.setStepsCompleted(0L);

                orderStep.setStepRealId(step.getId());
                orderStep.setStepId(step.getStepId());
                orderStep.setStepName(step.getStepName());
                orderStep.setStepDescription(step.getStepDescription());

                orderStep.setOrderProducts(orderProduct);

                orderSteps.add(orderStep);
            }

            addPackageStep(orderProduct, orderSteps);
        }
    }


    private void addPackageStep(
            OrderProducts orderProduct,
            List<OrderStepsToComplete> orderSteps) {

        OrderStepsToComplete packageStep = new OrderStepsToComplete();

        packageStep.setProductFinishStepStatus(
                ProductFinishStepStatus.NOT_STARTED
        );

        packageStep.setStepsNeeded(
                orderProduct.getAmountOfProduct()
        );

        packageStep.setStepsCompleted(0L);

        long nextStepId = orderSteps.stream()
                .map(OrderStepsToComplete::getStepId)
                .filter(Objects::nonNull)
                .mapToLong(Long::longValue)
                .max()
                .orElse(0L) + 1L;

        packageStep.setStepId(nextStepId);
        packageStep.setStepName("Package the product");
        packageStep.setStepDescription(
                "Package the product using the styrofoam bubble wrap"
        );

        packageStep.setOrderProducts(orderProduct);

        orderSteps.add(packageStep);
    }



    @SneakyThrows
    public List<OrderProducts> orderProductDataFiller(Orders order, Orders newOrder, boolean newCreating){




        List<OrderProducts> products = new ArrayList<>();
        for(var s : order.getProductsData()){


            Product product = null;
            ProductMultiple productMultiple = null;



            // custom product
            if(s.getCustomProduct() != null){

                System.out.println("Custommmmmmmmmmmmmmmmmmmmmmmm");

            }
            // multiple variant product
            if(s.getProductMultiple() != null){
                System.out.println("Multiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiii");
                productMultiple = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();
                product = productRepository.findById(productMultiple.getProduct().getId()).orElseThrow(()-> new ValidationException("Product not founds", Warnings.ERROR));


            }
            // normal product
            if(s.getProduct() != null){
                System.out.println("Normalllllllllllllllllllllllllll");
                product = productRepository.findById(s.getProduct().getId()).orElseThrow(()-> new ValidationException("Product not found", Warnings.ERROR));

            }





            if (s.getAmountOfProduct() <= 0 || s.getAmountOfProduct() >= 100) {
                throw  new ValidationException("Product quantity can only be from 1 to 99", Warnings.ERROR);
            }
//                if(product.getStockQuantity() < s.getAmountOfProduct()){
//                    throw new ValidationException(String.format("Order is not possible due to [%s] having less stock that is needed to fill the order | AVAILABLE STOCK %d | NEEDED STOCK %d",product.getProductName(),product.getStockQuantity(),s.getAmountOfProduct()), Warnings.ERROR);
//                }

            OrderProducts orderProducts = null;
            if (newCreating) {
                orderProducts = new OrderProducts();

            } else {
                orderProducts = orderProductsRepository.findById(s.getId()).orElseThrow();
            }

            List<OrderStepsToComplete> orderSteps = new ArrayList<>();

            // normal product or Multi variant product
            if(product != null || productMultiple != null) {

                orderProducts.setProduct(product);
                orderProducts.setProductMultiple(productMultiple);
                orderProducts.setCustomProduct(null);

                orderProducts.setOrder(newOrder);
                if (s.getProduct() != null) {
                    orderProducts.setCost(materialCost(s.getProduct().getId(), s.getAmountOfProduct(), false));
                } else {
                    orderProducts.setCost(materialCost(s.getProductMultiple().getId(), s.getAmountOfProduct(), true));
                }
                orderProducts.setAmountOfProduct(s.getAmountOfProduct());




//                // steps are done in main not in variants
//                Long sizeOfTheSteps = 0L;
//                if (product != null) {
//                    sizeOfTheSteps = Long.valueOf(product.getSteps().size());
//                }
//
//                Long i = 0L;
//
//                for (var step : product.getSteps()) {
//
//                    step.setUuId(UUID.randomUUID().toString());
//
//                    OrderStepsToComplete orderStep = new OrderStepsToComplete();
//                    if (product.isStockCalculatedManually()) {
//                        orderStep.setProductFinishStepStatus(
//                                ProductFinishStepStatus.NOT_STARTED
//                        );
//
//                        orderStep.setStepsNeeded(orderProducts.getAmountOfProduct());
//                        orderStep.setStepsCompleted(0L);
//
//                        orderStep.setStepId(1L);
//                        orderStep.setUuId(step.getUuId());
//                        orderStep.setStepRealId(step.getId());
//                        orderStep.setStepName("Package the product");
//                        orderStep.setStepDescription("Package the product using the styro foam bubble rap");
//
//                        orderStep.setOrderProducts(orderProducts);
//
//                        orderSteps.add(orderStep);
//                        break;
//                    } else {
//
//
//                        orderStep.setProductFinishStepStatus(
//                                ProductFinishStepStatus.NOT_STARTED
//                        );
//
//                        orderStep.setStepsNeeded(orderProducts.getAmountOfProduct());
//                        orderStep.setStepsCompleted(0L);
//                        orderStep.setUuId(step.getUuId());
//                        orderStep.setStepRealId(step.getId());
//                        orderStep.setStepId(step.getStepId());
//                        orderStep.setStepName(step.getStepName());
//                        orderStep.setStepDescription(step.getStepDescription());
//
//                        orderStep.setOrderProducts(orderProducts);
//
//                        orderSteps.add(orderStep);
//                    }
//
//                    i++;
//
//                    if (i.equals(sizeOfTheSteps)) {
//
//                        OrderStepsToComplete packageStep = new OrderStepsToComplete();
//
//                        packageStep.setProductFinishStepStatus(
//                                ProductFinishStepStatus.NOT_STARTED
//                        );
//
//                        packageStep.setStepsNeeded(orderProducts.getAmountOfProduct());
//                        packageStep.setStepsCompleted(0L);
//
//                        packageStep.setStepId(i);
//                        packageStep.setUuId(step.getUuId());
//                        packageStep.setStepRealId(step.getId());
//                        packageStep.setStepName("Package the product");
//                        packageStep.setStepDescription("Package the product using the styro foam bubble rap");
//
//                        packageStep.setOrderProducts(orderProducts);
//
//                        orderSteps.add(packageStep);
//                    }
//
//                }
//                orderProducts.setOrderSteps(orderSteps);


                products.add(orderProducts);
            }

            // custom product
            else{
                CustomProduct customProduct = s.getCustomProduct();
                    customProduct.setUser(newOrder.getUser());

                    // Set CustomProduct reference on images
                    if (customProduct.getImages() != null) {
                        for (ProductImageData image : customProduct.getImages()) {
                            image.setCustomProduct(customProduct);
                            image.setImageUrl(convertImages.saveImage(image.getImageData(),image.getImageUrl()));
                            image.setImageData(null);
                            image.setUser(newOrder.getUser());
                        }
                    }

                    // Set CustomProduct reference on materials
                    if (customProduct.getMaterials() != null) {
                        for (var material : customProduct.getMaterials()) {
                            material.setCustomProduct(customProduct);
                            material.setUser(newOrder.getUser());
                        }
                    }

                    // Set CustomProduct reference on finish steps
                    if (customProduct.getProductFinishSteps() != null) {
                        for (ProductFinishSteps step : customProduct.getProductFinishSteps()) {
                            step.setCustomProduct(customProduct);
                        }
                    }

                    customProduct = customProductRepository.save(customProduct);


                // Set OrderProducts
                orderProducts.setCustomProduct(customProduct);
                orderProducts.setProduct(null);
                orderProducts.setProductMultiple(null);
                orderProducts.setOrder(newOrder);
                orderProducts.setAmountOfProduct(s.getAmountOfProduct());
                orderProducts.setCost(s.getAmountOfProduct() * customProduct.getPrice());

//                Long sizeOfTheSteps = 0L;
//                if (product != null) {
//                    sizeOfTheSteps = Long.valueOf(product.getSteps().size());
//                }
//
//                Long i = 0L;
//
//                for (var step : s.getCustomProduct().getProductFinishSteps()) {
//                    step.setUuId(UUID.randomUUID().toString());
//
//                    OrderStepsToComplete orderStep = new OrderStepsToComplete();
//
//                        orderStep.setProductFinishStepStatus(
//                                ProductFinishStepStatus.NOT_STARTED
//                        );
//
//                        orderStep.setStepsNeeded(orderProducts.getAmountOfProduct());
//                        orderStep.setStepsCompleted(0L);
//                        orderStep.setUuId(step.getUuId());
//                        orderStep.setStepRealId(step.getId());
//                        orderStep.setStepId(step.getStepId());
//                        orderStep.setStepName(step.getStepName());
//                        orderStep.setStepDescription(step.getStepDescription());
//
//                        orderStep.setOrderProducts(orderProducts);
//
//                        orderSteps.add(orderStep);
//
//                    i++;
//
//                    if (i.equals(sizeOfTheSteps)) {
//
//                        OrderStepsToComplete packageStep = new OrderStepsToComplete();
//
//                        packageStep.setProductFinishStepStatus(
//                                ProductFinishStepStatus.NOT_STARTED
//                        );
//
//                        packageStep.setStepsNeeded(orderProducts.getAmountOfProduct());
//                        packageStep.setStepsCompleted(0L);
//
//                        packageStep.setStepId(i);
//                        packageStep.setUuId(step.getUuId());
//                        packageStep.setStepRealId(step.getId());
//                        packageStep.setStepName("Package the product");
//                        packageStep.setStepDescription("Package the product using the styro foam bubble rap");
//
//                        packageStep.setOrderProducts(orderProducts);
//
//                        orderSteps.add(packageStep);
//                    }
//
//                }
//
//                orderProducts.setOrderSteps(orderSteps);


                products.add(orderProducts);


            }
        }



        return products;

    }



    @Transactional
    public void addStepsToOrders(Long orderId) {

        Orders order = orderRepository.findById(orderId).orElseThrow();

        for (var s : order.getProductsData()) {

            List<OrderStepsToComplete> orderSteps = new ArrayList<>();

            Product product = null;
            ProductMultiple productMultiple = null;


            // custom product
            if (s.getCustomProduct() != null) {

                System.out.println("Custommmmmmmmmmmmmmmmmmmmmmmm");

            }
            // multiple variant product
            if (s.getProductMultiple() != null) {
                System.out.println("Multiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiiii");
                productMultiple = multipleProductRepository.findById(s.getProductMultiple().getId()).orElseThrow();
                product = productRepository.findById(productMultiple.getProduct().getId()).orElseThrow(() -> new ValidationException("Product not founds", Warnings.ERROR));


            }
            // normal product
            if (s.getProduct() != null) {
                System.out.println("Normalllllllllllllllllllllllllll");
                product = productRepository.findById(s.getProduct().getId()).orElseThrow(() -> new ValidationException("Product not found", Warnings.ERROR));

            }

            if(product != null || productMultiple != null) {

                                // steps are done in main not in variants
                Long sizeOfTheSteps = 0L;
                if (product != null) {
                    sizeOfTheSteps = Long.valueOf(product.getSteps().size());
                }

                Long i = 0L;

                for (var step : product.getSteps()) {

                    step.setUuId(UUID.randomUUID().toString());

                    OrderStepsToComplete orderStep = new OrderStepsToComplete();
                    if (product.isStockCalculatedManually()) {
                        orderStep.setProductFinishStepStatus(
                                ProductFinishStepStatus.NOT_STARTED
                        );

                        orderStep.setStepsNeeded(s.getAmountOfProduct());
                        orderStep.setStepsCompleted(0L);

                        orderStep.setStepId(1L);
                        orderStep.setUuId(step.getUuId());
                        orderStep.setStepRealId(step.getId());
                        orderStep.setStepName("Package the product");
                        orderStep.setStepDescription("Package the product using the styro foam bubble rap");

                        orderStep.setOrderProducts(s);

                        orderSteps.add(orderStep);
                        break;
                    } else {


                        orderStep.setProductFinishStepStatus(
                                ProductFinishStepStatus.NOT_STARTED
                        );

                        orderStep.setStepsNeeded(s.getAmountOfProduct());
                        orderStep.setStepsCompleted(0L);
                        orderStep.setUuId(step.getUuId());
                        orderStep.setStepRealId(step.getId());
                        orderStep.setStepId(step.getStepId());
                        orderStep.setStepName(step.getStepName());
                        orderStep.setStepDescription(step.getStepDescription());

                        orderStep.setOrderProducts(s);

                        orderSteps.add(orderStep);
                    }

                    i++;

                    if (i.equals(sizeOfTheSteps)) {

                        OrderStepsToComplete packageStep = new OrderStepsToComplete();

                        packageStep.setProductFinishStepStatus(
                                ProductFinishStepStatus.NOT_STARTED
                        );

                        packageStep.setStepsNeeded(s.getAmountOfProduct());
                        packageStep.setStepsCompleted(0L);

                        packageStep.setStepId(i);
                        packageStep.setUuId(step.getUuId());
                        packageStep.setStepRealId(step.getId());
                        packageStep.setStepName("Package the product");
                        packageStep.setStepDescription("Package the product using the styro foam bubble rap");

                        packageStep.setOrderProducts(s);

                        orderSteps.add(packageStep);
                    }

                }
                s.getOrderSteps().clear();
                s.getOrderSteps().addAll(orderSteps);

            }

            else{

                Long sizeOfTheSteps = 0L;
                if (product != null) {
                    sizeOfTheSteps = Long.valueOf(product.getSteps().size());
                }

                Long i = 0L;

                for (var step : s.getCustomProduct().getProductFinishSteps()) {
                    step.setUuId(UUID.randomUUID().toString());

                    OrderStepsToComplete orderStep = new OrderStepsToComplete();

                        orderStep.setProductFinishStepStatus(
                                ProductFinishStepStatus.NOT_STARTED
                        );

                        orderStep.setStepsNeeded(s.getAmountOfProduct());
                        orderStep.setStepsCompleted(0L);
                        orderStep.setUuId(step.getUuId());
                        orderStep.setStepRealId(step.getId());
                        orderStep.setStepId(step.getStepId());
                        orderStep.setStepName(step.getStepName());
                        orderStep.setStepDescription(step.getStepDescription());

                        orderStep.setOrderProducts(s);

                        orderSteps.add(orderStep);

                    i++;

                    if (i.equals(sizeOfTheSteps)) {

                        OrderStepsToComplete packageStep = new OrderStepsToComplete();

                        packageStep.setProductFinishStepStatus(
                                ProductFinishStepStatus.NOT_STARTED
                        );

                        packageStep.setStepsNeeded(s.getAmountOfProduct());
                        packageStep.setStepsCompleted(0L);

                        packageStep.setStepId(i);
                        packageStep.setUuId(step.getUuId());
                        packageStep.setStepRealId(step.getId());
                        packageStep.setStepName("Package the product");
                        packageStep.setStepDescription("Package the product using the styro foam bubble rap");

                        packageStep.setOrderProducts(s);

                        orderSteps.add(packageStep);
                    }

                }

                s.getOrderSteps().clear();
                s.getOrderSteps().addAll(orderSteps);
            }








        }


        orderRepository.save(order);














        }



    // ===============================================================
    // Calculate material cost according to product
    // ===============================================================
    public Double materialCost(Long productId, Long amountTaken, boolean multi){

        Double price = 0.0;

        if(multi){
            ProductMultiple productMultiple = multipleProductRepository.findById(productId).orElseThrow();
            price = productMultiple.getPrice();
        }
        else {
            Product product = productRepository.findById(productId).orElseThrow();
            price = product.getPrice();
        }

        return price * amountTaken;


    }



}
