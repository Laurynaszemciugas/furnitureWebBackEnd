package com.example.jwt_demo.Common;

import com.example.jwt_demo.DTOS.Order.MaterialTakenCount;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Entity.OrderJoin.OrderProducts;
import com.example.jwt_demo.Entity.OrderJoin.OrderStepsToComplete;
import com.example.jwt_demo.Enums.*;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.controller.EmailSenderContoller;
import com.example.jwt_demo.repository.*;
import com.example.jwt_demo.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CompletableFuture;

@Service
public class DatabaseChecks {

    @Autowired
    UserRepository userRepository;
    @Autowired
    ProductRepository productRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    Logic logic;

    @Autowired
    ActionMaker actionMaker;

    @Autowired
    EmployeeRepository employeeRepository;

    @Autowired
    EmailSenderContoller emailSenderContoller;

    @Autowired
    ProvidedDataChecker providedDataChecker;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    OrderStepsToCompleteRepository orderStepsToCompleteRepository;

    @Autowired
    CustomProductRepository customProductRepository;

    @Autowired
    GmailHTML gmailHTML;


    StringBuilder message = new StringBuilder();

    Long itemCount = 0L;


    // adds reserve and the order status according to the actual items
    public void addReserveFromCreatedOrder(Long orderId) {

        Orders order = orderRepository.findById(orderId).orElseThrow();




        for (var productData : new ArrayList<>(order.getProductsData())) {


            if(productData.getCustomProduct() != null){


                Long amountOfProductTaken = productData.getAmountOfProduct();


                for (var materials : productData.getCustomProduct().getMaterials()) {
                    Long materialNeededForOne = materials.getAmountUsed();


                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();

                    Long materialStock = material.getInStock();

                    if (materialStock - (materialNeededForOne * amountOfProductTaken) < 0) {
                        order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                        orderRepository.save(order);
                        //throw new ValidationException("Order is not possible it was set to LACK OF SUPPLY", Warnings.WARNING);
                        return;
                    } else {

                        order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);
                        orderRepository.save(order);
                    }

                    material.setInStock(materialStock - (materialNeededForOne * amountOfProductTaken));
                    material.setReserved(material.getReserved() + (materialStock - (materialStock - (materialNeededForOne * amountOfProductTaken))));

                    materialRepository.save(material);

                    logic.materialMovementTracker(order.getUser().getId(),orderId, material.getId(),materialStock,material.getInStock());

                }
            }

            if(productData.getProduct() != null && productData.getProduct().getMultipleItems()) {


                ProductMultiple product = multipleProductRepository.findById(productData.getProductMultiple().getId()).orElseThrow(() -> new ValidationException("No product found ", Warnings.ERROR));

                if(product.isStockCalculatedManually()){

                    Long needed = productData.getAmountOfProduct();
                    Long inStock = product.getStockQuantity();

                    if(needed > inStock){
                        order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                        orderRepository.save(order);
                    }
                    else{
                        order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);
                        orderRepository.save(order);

                        product.setStockQuantity(inStock-needed);
                        multipleProductRepository.save(product);

                    }

                    continue;
                }

                Long amountOfProductTaken = productData.getAmountOfProduct();

                for (var materials : product.getMaterials()) {
                    Long materialNeededForOne = materials.getAmountUsed();

                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();
                    Long materialStock = material.getInStock();

                    if (materialStock - (materialNeededForOne * amountOfProductTaken) < 0) {
                        order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                        orderRepository.save(order);
                        //throw new ValidationException("Order is not possible it was set to LACK OF SUPPLY", Warnings.WARNING);
                        return;
                    } else {

                        order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);
                        orderRepository.save(order);
                    }

                    material.setInStock(materialStock - (materialNeededForOne * amountOfProductTaken));
                    material.setReserved(material.getReserved() + (materialStock - (materialStock - (materialNeededForOne * amountOfProductTaken))));

                    materialRepository.save(material);

                    logic.materialMovementTracker(order.getUser().getId(),orderId, material.getId(),materialStock,material.getInStock());

                }
            }

            if(productData.getProduct() != null && !productData.getProduct().getMultipleItems()) {


                Product product = productRepository.findById(productData.getProduct().getId()).orElseThrow(() -> new ValidationException("No product found ", Warnings.ERROR));

                if(product.isStockCalculatedManually()){

                    Long needed = productData.getAmountOfProduct();
                    Long inStock = product.getStockQuantity();


                    if(needed > inStock){
                        order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                        orderRepository.save(order);
                    }
                    else{
                        order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);
                        orderRepository.save(order);

                        product.setStockQuantity(inStock-needed);
                        productRepository.save(product);
                    }

                    continue;
                }

                Long amountOfProductTaken = productData.getAmountOfProduct();

                for (var materials : product.getMaterials()) {
                    Long materialNeededForOne = materials.getAmountUsed();

                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();
                    Long materialStock = material.getInStock();


                    if (materialStock - (materialNeededForOne * amountOfProductTaken) < 0) {
                        order.setOrderStatus(OrderStatus.LACK_OF_SUPPLY);
                        orderRepository.save(order);
                        //throw new ValidationException("Order is not possible it was set to LACK OF SUPPLY", Warnings.WARNING);
                        return;
                    } else {

                        order.setOrderStatus(OrderStatus.AWAITING_CONFIRMATION);
                        orderRepository.save(order);
                    }

                    material.setInStock(materialStock - (materialNeededForOne * amountOfProductTaken));
                    material.setReserved(material.getReserved() + (materialStock - (materialStock - (materialNeededForOne * amountOfProductTaken))));

                    materialRepository.save(material);

                    logic.materialMovementTracker(order.getUser().getId(),orderId, material.getId(),materialStock,material.getInStock());

                }
            }



        }


    }

    public void orderFinishedDeductReserve(Long orderId) {

        Orders order = orderRepository.findById(orderId).orElseThrow();

        for (var orderProducts : order.getProductsData()) {


            if(orderProducts.getProductMultiple() != null){
                ProductMultiple product = multipleProductRepository.findById(orderProducts.getProduct().getId()).orElseThrow();
                for (var mats : product.getMaterials()) {

                    Materials material = mats.getMaterials();

                    Long reserved = material.getReserved();

                    Long totalAmountOfMaterials = orderProducts.getAmountOfProduct() * mats.getAmountUsed();

                    material.setReserved(reserved - totalAmountOfMaterials);

                    materialRepository.save(material);

                }

            }
            else {

                Product product = productRepository.findById(orderProducts.getProduct().getId()).orElseThrow();
                for (var mats : product.getMaterials()) {

                    Materials material = mats.getMaterials();

                    Long reserved = material.getReserved();

                    Long totalAmountOfMaterials = orderProducts.getAmountOfProduct() * mats.getAmountUsed();

                    material.setReserved(reserved - totalAmountOfMaterials);

                    materialRepository.save(material);

                }
            }
        }







    }


//    for(var productData : order.getProductsData()){
//
//        Long amountOfProductTaken = productData.getAmountOfProduct();
//
//
//        Product product = productRepository.findById(productData.getProduct().getId()).orElseThrow();
//
//        Long productInStock = product.getStockQuantity();
//
//        product.setStockQuantity(productInStock - amountOfProductTaken);
//
//
//

//    }


    public void calculateProductsStock(Long userId, boolean changeMaterialSupply) {

        List<User> user = userRepository.findAll();

        Long stockWas = 0L;
        Long stockNew = 0L;




        if (userId == null) {
            user = userRepository.findAll();
        } else {
            User singleUser = userRepository.findById(userId).orElseThrow();

            user.add(singleUser);

        }

        // calculate custom product stocks
        for (var s : user) {

            List<CustomProduct> customProducts = productRepository.getCustomProductsAccordingToUserId(s.getId());


            for(var prods : customProducts){

                String limitingMaterial = null;
                Long lowestAmountToMake = 0L;


                if(prods.getMaterials().isEmpty()){
                    prods.setStock(Stock.No_Stock);
                    prods.setStockQuantity(0L);
                    customProductRepository.save(prods);
                    continue;
                }


                for (var matStats : prods.getMaterials()) {

                    if (prods.getMaterials().isEmpty()) {
                        continue;
                    }




                    Long amountUsed = matStats.getAmountUsed();
                    Long materialStock = matStats.getMaterials().getInStock();
                    String materialName = matStats.getMaterials().getMaterialName();

                    System.out.println("Material stock " + materialStock);

                    System.out.println("amount used " + amountUsed);

                    Long canProduce = materialStock / amountUsed;

                    stockWas = matStats.getMaterials().getInStock();
                    stockNew = Math.abs(stockWas - amountUsed);





                    if (limitingMaterial == null && lowestAmountToMake == 0) {
                        lowestAmountToMake = canProduce;
                        limitingMaterial = materialName;
                    }

                    if (canProduce <= lowestAmountToMake) {
                        lowestAmountToMake = canProduce;
                        limitingMaterial = materialName;
                    }

                }


                Long lowThreshold = prods.getLowStockThreshold();
                if(lowThreshold == null){
                    lowThreshold = 1L;
                    prods.setLowStockThreshold(1L);
                }

                if (lowestAmountToMake > lowThreshold) {
                    prods.setStock(Stock.In_Stock);
                }
                if (lowestAmountToMake <= lowThreshold) {
                    prods.setStock(Stock.Low_Stock);
                }
                if (lowestAmountToMake == 0) {
                    prods.setStock(Stock.No_Stock);
                }

                prods.setStockQuantity(lowestAmountToMake);



                customProductRepository.save(prods);


                actionMaker.makeAction(String.format("Stock of %s was was changed",prods.getProductName()),s.getId(),null, ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.System_Check);

            }

            }






        // calculate the product and multi variant stock
        for (var s : user) {


            List<Product> product = productRepository.getProductsAccordingToUserId(s.getId());




            for (var prods : product) {

                if(prods.getMultipleItems() == true) {





                    for(var multi : prods.getProductMultiples()) {

                        String limitingMaterial = null;
                        Long lowestAmountToMake = 0L;

                        System.out.println(multi.getMaterials());

                        if (multi.isStockCalculatedManually()) {
                            continue;
                        }

                        if(multi.getMaterials().isEmpty()){
                            multi.setStock(Stock.No_Stock);
                            multi.setStockQuantity(0L);
                            multipleProductRepository.save(multi);
                            continue;
                        }


                        for (var matStats : multi.getMaterials()) {


                            Long amountUsed = matStats.getAmountUsed();
                            Long materialStock;
                            String materialName;
                            Long canProduce;
                            try {
                                materialStock = matStats.getMaterials().getInStock();
                                materialName = matStats.getMaterials().getMaterialName();
                                canProduce= materialStock / amountUsed;

                            } catch (Exception e) {


                                System.out.println("EROR ON THE DATABASE CHECKS");

                                continue;
                            }

                            stockWas = matStats.getMaterials().getInStock();
                            stockNew = Math.abs(stockWas - amountUsed);


                            if (limitingMaterial == null && lowestAmountToMake == 0) {
                                lowestAmountToMake = canProduce;
                                limitingMaterial = materialName;
                            }

                            if (canProduce <= lowestAmountToMake) {
                                lowestAmountToMake = canProduce;
                                limitingMaterial = materialName;
                            }

                        }


                        Long lowThreshold = multi.getLowStockThreshold();

                        if (lowestAmountToMake > lowThreshold) {
                            multi.setStock(Stock.In_Stock);
                        }
                        if (lowestAmountToMake <= lowThreshold) {
                            multi.setStock(Stock.Low_Stock);
                        }
                        if (lowestAmountToMake == 0) {
                            multi.setStock(Stock.No_Stock);
                        }

                        multi.setStockQuantity(lowestAmountToMake);


                        multipleProductRepository.save(multi);


                        actionMaker.makeAction(String.format("Stock of %s was was changed", prods.getProductName()), s.getId(), null, ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.System_Check);

                    }
                }

                else{


                    String limitingMaterial = null;
                    Long lowestAmountToMake = 0L;

                    if (prods.isStockCalculatedManually()) {
                        continue;
                    }

                    if(prods.getMaterials().isEmpty()){
                        prods.setStock(Stock.No_Stock);
                        prods.setStockQuantity(0L);
                        productRepository.save(prods);
                        continue;
                    }


                    for (var matStats : prods.getMaterials()) {

                        if (prods.getMaterials().isEmpty()) {
                            continue;
                        }




                        Long amountUsed = matStats.getAmountUsed();
                        Long materialStock = matStats.getMaterials().getInStock();
                        String materialName = matStats.getMaterials().getMaterialName();

                        System.out.println("Material stock " + materialStock);

                        System.out.println("amount used " + amountUsed);

                        Long canProduce = materialStock / amountUsed;

                        stockWas = matStats.getMaterials().getInStock();
                        stockNew = Math.abs(stockWas - amountUsed);





                        if (limitingMaterial == null && lowestAmountToMake == 0) {
                            lowestAmountToMake = canProduce;
                            limitingMaterial = materialName;
                        }

                        if (canProduce <= lowestAmountToMake) {
                            lowestAmountToMake = canProduce;
                            limitingMaterial = materialName;
                        }

                    }


                    Long lowThreshold = prods.getLowStockThreshold();

                    if (lowestAmountToMake > lowThreshold) {
                        prods.setStock(Stock.In_Stock);
                    }
                    if (lowestAmountToMake <= lowThreshold) {
                        prods.setStock(Stock.Low_Stock);
                    }
                    if (lowestAmountToMake == 0) {
                        prods.setStock(Stock.No_Stock);
                    }

                    prods.setStockQuantity(lowestAmountToMake);



                    productRepository.save(prods);


                    actionMaker.makeAction(String.format("Stock of %s was was changed",prods.getProductName()),s.getId(),null, ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.System_Check);

                }






            }


        }


    }


    // Just changes the materials status thats it can be transferred to the DB
    public void calculateMaterialsStock(Long orderId) {


        Orders order = orderRepository.findById(orderId).orElseThrow();





        for (var prods : order.getProductsData()) {

            //Custom
            if(prods.getCustomProduct() != null){


                Long amountOfProductTaken = prods.getAmountOfProduct();

                for (var mats : prods.getCustomProduct().getMaterials()) {


                    Materials mat = materialRepository.findById(mats.getMaterials().getId()).orElseThrow();

                    Long materialUsed = mats.getAmountUsed();

                    Long getStock = mat.getInStock();


                    Long newStock = getStock - (materialUsed * amountOfProductTaken);

                    if (newStock < 0) {
                        newStock = 0L;
                    }

                    //mat.setInStock(newStock);

                    Long lowThreshold = mat.getMinThresHold();

                    if (getStock > lowThreshold) {
                        mat.setStock(Stock.In_Stock);
                    }
                    if (getStock <= lowThreshold) {
                        mat.setStock(Stock.Low_Stock);
                    }
                    if (getStock == 0) {
                        mat.setStock(Stock.No_Stock);
                    }

                    materialRepository.save(mat);


                }


            }


            // Multi variant
            if(prods.getProductMultiple() != null){


                if (prods.getProductMultiple().isStockCalculatedManually()) {



                    continue;
                }


                Long amountOfProductTaken = prods.getAmountOfProduct();
                Long remainingProduct = prods.getProductMultiple().getStockQuantity();

                for (var mats : prods.getProductMultiple().getMaterials()) {


                    Materials mat = materialRepository.findById(mats.getMaterials().getId()).orElseThrow();

                    Long materialUsed = mats.getAmountUsed();

                    Long getStock = mat.getInStock();


                    Long newStock = getStock - (materialUsed * amountOfProductTaken);

                    if (newStock < 0) {
                        newStock = 0L;
                    }

                    //mat.setInStock(newStock);

                    Long lowThreshold = mat.getMinThresHold();

                    if (getStock > lowThreshold) {
                        mat.setStock(Stock.In_Stock);
                    }
                    if (getStock <= lowThreshold) {
                        mat.setStock(Stock.Low_Stock);
                    }
                    if (getStock == 0) {
                        mat.setStock(Stock.No_Stock);
                    }


                    materialRepository.save(mat);


                }
            }

            // Normal Products
            if(prods.getProduct() != null){

            if (prods.getProduct().isStockCalculatedManually()) {

                continue;
            }


            Long amountOfProductTaken = prods.getAmountOfProduct();
            Long remainingProduct = prods.getProduct().getStockQuantity();

            for (var mats : prods.getProduct().getMaterials()) {


                Materials mat = materialRepository.findById(mats.getMaterials().getId()).orElseThrow();

                Long materialUsed = mats.getAmountUsed();

                Long getStock = mat.getInStock();


                Long newStock = getStock - (materialUsed * amountOfProductTaken);

                if (newStock < 0) {
                    newStock = 0L;
                }

                //mat.setInStock(newStock);

                Long lowThreshold = mat.getMinThresHold();

                if (getStock > lowThreshold) {
                    mat.setStock(Stock.In_Stock);
                }
                if (getStock <= lowThreshold) {
                    mat.setStock(Stock.Low_Stock);
                }
                if (getStock == 0) {
                    mat.setStock(Stock.No_Stock);
                }

                materialRepository.save(mat);


            }


        }
        }


    }


    public void checkIfOrderPossible(Long orderId, Orders oldOrder){

        Orders order = orderRepository.findById(orderId).orElseThrow();

        for (var prods : order.getProductsData()) {

            if(prods.getProductMultiple() != null && prods.getProduct() != null){

                OrderProducts old = oldOrder.getProductsData().stream().filter(p->  p.getProductMultiple() != null && p.getProductMultiple().getId().equals(prods.getProduct().getId())).findFirst().orElse(null);

                if (prods.getProductMultiple().isStockCalculatedManually()) {

                    Long amountWasUsed;
                    if(old != null) {
                        amountWasUsed = old.getAmountOfProduct();
                    }
                    else{
                        amountWasUsed = 0L;
                    }



                    Long amountUsedUpdated = prods.getAmountOfProduct();
                    Long productStock = prods.getProductMultiple().getStockQuantity();

                    Long taken = amountUsedUpdated - amountWasUsed;


                    System.out.println("===========================================================");

                    System.out.println("Amount was used so old order - " + amountWasUsed);
                    System.out.println("Amount new used - " + amountUsedUpdated);
                    System.out.println("Amount taken - " + taken);

                    System.out.println("===========================================================");

                    System.out.println("product stock - " + productStock);


                    if(taken > productStock){

                        String productName = prods.getProductMultiple().getProductName();


                        throw new ValidationException("Order cannot be filled due to product stock (Manually set) [" + productName +"]", Warnings.ERROR);
                    }


                    continue;
                }

                Long amountOfProductTaken = prods.getAmountOfProduct();
                Long remainingProduct = prods.getProductMultiple().getStockQuantity();



                if(old != null) {

                    amountOfProductTaken = amountOfProductTaken - old.getAmountOfProduct();
                }

                if (amountOfProductTaken > remainingProduct) {
                    String productName = prods.getProductMultiple().getProductName();

                    throw new ValidationException("Order cannot be filled due to product stock [" + productName +"]", Warnings.ERROR);
                }


            }


            if(prods.getProductMultiple() == null && prods.getProduct() != null){

                OrderProducts old = oldOrder.getProductsData().stream().filter(p-> p.getProduct() != null && p.getProduct().getId().equals(prods.getProduct().getId())).findFirst().orElse(null);

                if (prods.getProduct().isStockCalculatedManually()) {

                    Long amountWasUsed;
                    if(old != null) {
                        amountWasUsed = old.getAmountOfProduct();
                    }
                    else{
                        amountWasUsed = 0L;
                    }



                    Long amountUsedUpdated = prods.getAmountOfProduct();
                    Long productStock = prods.getProduct().getStockQuantity();

                    Long taken = amountUsedUpdated - amountWasUsed;


                    System.out.println("===========================================================");

                    System.out.println("Amount was used so old order - " + amountWasUsed);
                    System.out.println("Amount new used - " + amountUsedUpdated);
                    System.out.println("Amount taken - " + taken);

                    System.out.println("===========================================================");

                    System.out.println("product stock - " + productStock);


                    if(taken > productStock){

                        String productName = prods.getProduct().getProductName();


                        throw new ValidationException("Order cannot be filled due to product stock (Manually set) [" + productName +"]", Warnings.ERROR);
                    }


                    continue;
                }

                Long amountOfProductTaken = prods.getAmountOfProduct();
                Long remainingProduct = prods.getProduct().getStockQuantity();



                if(old != null) {

                    amountOfProductTaken = amountOfProductTaken - old.getAmountOfProduct();
                }

                if (amountOfProductTaken > remainingProduct) {
                    String productName = prods.getProduct().getProductName();

                    throw new ValidationException("Order cannot be filled due to product stock [" + productName +"]", Warnings.ERROR);
                }

            }

            if(prods.getProductMultiple() == null && prods.getProduct() == null){
               continue;
            }


        }
    }

    public void checkIfOrderDoesntTakeTooMuchSupply(Long orderId, Orders oldOrder){


        List<MaterialTakenCount> materialTakenCounts = new ArrayList<>();


        Orders newOrder = orderRepository.findById(orderId).orElseThrow();



        for(var productNew : newOrder.getProductsData()) {

            if(productNew.getProductMultiple() != null){

                if (productNew.getProductMultiple().isStockCalculatedManually()) {
                    continue;
                }

                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProductMultiple() != null && p.getProductMultiple().getId().equals(productNew.getProductMultiple().getId()))
                        .findFirst()
                        .orElse(null);


                //productNew.getProduct().getId()

                for (var material : productNew.getProductMultiple().getMaterials()) {

                    Long newOrderMaterialCount = 0L;
                    Long oldOrderMaterialCount = 0L;
                    Long totalMaterialStock = 0L;

                    if (productOld != null) {
                        oldOrderMaterialCount = productOld.getAmountOfProduct() * material.getAmountUsed();
                    }

                    newOrderMaterialCount = productNew.getAmountOfProduct() * material.getAmountUsed();
                    totalMaterialStock = material.getMaterials().getInStock();

                    if (newOrderMaterialCount == oldOrderMaterialCount) {
                        continue;
                    }

                    Long taken = newOrderMaterialCount - oldOrderMaterialCount;


                    if(materialTakenCounts.isEmpty()){
                        materialTakenCounts.add(new MaterialTakenCount(material.getMaterials().getId(),taken));
                    }
                    else {
                        for (var s : materialTakenCounts) {

                            if (s.getId().equals(material.getMaterials().getId())) {
                                s.setAmountTaken((s.getAmountTaken() + taken));
                            } else {
                                s.setId(material.getMaterials().getId());
                                s.setAmountTaken(taken);
                            }
                        }
                    }






                }

            }

            if(productNew.getProductMultiple() == null && productNew.getProduct() != null) {

                if (productNew.getProduct().isStockCalculatedManually()) {
                    continue;
                }

                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProduct() != null && p.getProduct().getId().equals(productNew.getProduct().getId()))
                        .findFirst()
                        .orElse(null);

                for (var material : productNew.getProduct().getMaterials()) {

                    Long newOrderMaterialCount = 0L;
                    Long oldOrderMaterialCount = 0L;
                    Long totalMaterialStock = 0L;

                    if (productOld != null) {
                        oldOrderMaterialCount = productOld.getAmountOfProduct() * material.getAmountUsed();
                    }

                    newOrderMaterialCount = productNew.getAmountOfProduct() * material.getAmountUsed();
                    totalMaterialStock = material.getMaterials().getInStock();

                    if (newOrderMaterialCount == oldOrderMaterialCount) {
                        continue;
                    }

                    Long taken = newOrderMaterialCount - oldOrderMaterialCount;

                    if(materialTakenCounts.isEmpty()){
                        materialTakenCounts.add(new MaterialTakenCount(material.getMaterials().getId(),taken));
                    }
                    else {
                        for (var s : materialTakenCounts) {

                            if (s.getId().equals(material.getMaterials().getId())) {
                                s.setAmountTaken((s.getAmountTaken() + taken));
                            } else {
                                s.setId(material.getMaterials().getId());
                                s.setAmountTaken(taken);
                            }
                        }
                    }


                }


            }

            if(productNew.getCustomProduct() != null){


                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p ->  p.getCustomProduct() != null &&  p.getCustomProduct().getId().equals(productNew.getCustomProduct().getId()))
                        .findFirst()
                        .orElse(null);

                for (var material : productNew.getCustomProduct().getMaterials()) {

                    Long newOrderMaterialCount = 0L;
                    Long oldOrderMaterialCount = 0L;
                    Long totalMaterialStock = 0L;

                    if (productOld != null) {
                        oldOrderMaterialCount = productOld.getAmountOfProduct() * material.getAmountUsed();
                    }

                    newOrderMaterialCount = productNew.getAmountOfProduct() * material.getAmountUsed();
                    totalMaterialStock = material.getMaterials().getInStock();

                    if (newOrderMaterialCount == oldOrderMaterialCount) {
                        continue;
                    }

                    Long taken = newOrderMaterialCount - oldOrderMaterialCount;

                    if(materialTakenCounts.isEmpty()){
                        materialTakenCounts.add(new MaterialTakenCount(material.getMaterials().getId(),taken));
                    }
                    else {
                        for (var s : materialTakenCounts) {

                            if (s.getId().equals(material.getMaterials().getId())) {
                                s.setAmountTaken((s.getAmountTaken() + taken));
                            } else {
                                s.setId(material.getMaterials().getId());
                                s.setAmountTaken(taken);
                            }
                        }
                    }


                }


            }







            for(var s : materialTakenCounts){


                    Materials mat = materialRepository.findById(s.getId()).orElseThrow();


                    if(s.getAmountTaken() > mat.getInStock()){
                        throw new ValidationException("Order cannot be filled due chosen products combined materials are exceeding the storage amount", Warnings.ERROR);
                    }


                }




        }
    }






    public void checkOrderSteps(Long orderId, Orders oldOrder){

        Orders newOrder = orderRepository.findById(orderId).orElseThrow();
        System.out.println("stepsssssssssssssssssssss");

        System.out.println("New order");
        for(var s : newOrder.getProductsData()){
            System.out.println(s);
        }
        System.out.println("Old order");
        for(var s : oldOrder.getProductsData()){
            System.out.println(s);
        }
        System.out.println("stepsssssssssssssssssssss");




        for(var prod : new ArrayList<>(newOrder.getProductsData())){

            System.out.println("Source");
            System.out.println(prod.getId());
            System.out.println(prod.getCreated());
            System.out.println("Source");


            if(prod.getProductMultiple() != null){

                System.out.println(prod.getProductMultiple().getId());

                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProductMultiple()!=null && p.getProductMultiple().getId().equals(prod.getProductMultiple().getId()))
                        .findFirst()
                        .orElse(null);

                if (productOld == null) {

                    System.out.println("found added product");

                    // find product and its stepp and copy them
                    List<OrderStepsToComplete> steps = new ArrayList<>();

                    for(var step : prod.getProduct().getSteps()){

                        if(step.getUuId() == null){
                            step.setUuId(UUID.randomUUID().toString());
                        }

                        OrderStepsToComplete orderStepsToComplete = new OrderStepsToComplete();

                        orderStepsToComplete.setStepId(step.getId());
                        orderStepsToComplete.setStepRealId(step.getId());
                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setEmployee(null);
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.NOT_STARTED);
                        orderStepsToComplete.setOrderProducts(prod);
                        orderStepsToComplete.setUuId(step.getUuId());

                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(0L);



                        steps.add(orderStepsToComplete);

                    }


                    if(prod.getOrderSteps() == null){
                        prod.setOrderSteps(steps);
                    }
                    else {
                        prod.getOrderSteps().addAll(steps);
                    }

                    orderRepository.save(newOrder);




                }
                else{
                    List<OrderStepsToComplete> steps = new ArrayList<>();
                    for(var step : prod.getProduct().getSteps()){

                        if(orderStepsToCompleteRepository.getOrderStepsToComplete(prod.getId(),step.getUuId()) == null){
                            continue;
                        }

                        OrderStepsToComplete orderStepsToComplete = orderStepsToCompleteRepository.findById(orderStepsToCompleteRepository.getOrderStepsToComplete(prod.getId(),step.getUuId())).orElseThrow();


                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.IN_PROGRESS);
                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(orderStepsToComplete.getStepsCompleted() < prod.getAmountOfProduct() ?  orderStepsToComplete.getStepsCompleted() :  prod.getAmountOfProduct());



                        steps.add(orderStepsToComplete);


                    }


                    prod.getOrderSteps().addAll(steps);
                    orderRepository.save(newOrder);
                }

            }

            if(prod.getProductMultiple() == null && prod.getProduct() != null){

                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProduct() != null && p.getProduct().getId().equals(prod.getProduct().getId()))
                        .findFirst()
                        .orElse(null);

                if (productOld == null) {

                    System.out.println("found added product");

                    // find product and its stepp and copy them
                    List<OrderStepsToComplete> steps = new ArrayList<>();

                    for(var step : prod.getProduct().getSteps()){


                        if(step.getUuId() == null){
                            step.setUuId(UUID.randomUUID().toString());
                        }

                        OrderStepsToComplete orderStepsToComplete = new OrderStepsToComplete();

                        orderStepsToComplete.setStepId(step.getId());
                        orderStepsToComplete.setStepRealId(step.getId());
                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setEmployee(null);
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.NOT_STARTED);
                        orderStepsToComplete.setOrderProducts(prod);
                        orderStepsToComplete.setUuId(step.getUuId());

                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(0L);



                        steps.add(orderStepsToComplete);

                    }


                    if(prod.getOrderSteps() == null){
                        prod.setOrderSteps(steps);
                    }
                    else {
                        prod.getOrderSteps().addAll(steps);
                    }

                    orderRepository.save(newOrder);




                }

                else{
                    List<OrderStepsToComplete> steps = new ArrayList<>();
                    for(var step : prod.getProduct().getSteps()){

                        System.out.println("test");
                        System.out.println(productOld.getId());
                        System.out.println(step.getUuId());

                        if(orderStepsToCompleteRepository.getOrderStepsToComplete(productOld.getId(),step.getUuId()) == null){
                            continue;
                        }


                        OrderStepsToComplete orderStepsToComplete = orderStepsToCompleteRepository.findById(orderStepsToCompleteRepository.getOrderStepsToComplete(prod.getId(),step.getUuId())).orElseThrow();

                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.IN_PROGRESS);
                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(orderStepsToComplete.getStepsCompleted() < prod.getAmountOfProduct() ?  orderStepsToComplete.getStepsCompleted() :  prod.getAmountOfProduct());



                        steps.add(orderStepsToComplete);


                    }


                    if(prod.getOrderSteps() != null) {
                        prod.getOrderSteps().addAll(steps);
                    }
                    orderRepository.save(newOrder);
                }

            }

            // add order steps of the custom
            if(prod.getCustomProduct() != null){
                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getCustomProduct() != null && p.getCustomProduct().getId().equals(prod.getCustomProduct().getId()))
                        .findFirst()
                        .orElse(null);

                if (productOld == null) {

                    System.out.println("found added product");

                    // find product and its stepp and copy them
                    List<OrderStepsToComplete> steps = new ArrayList<>();

                    for(var step : prod.getCustomProduct().getProductFinishSteps()){

                        if(step.getUuId() == null){
                            step.setUuId(UUID.randomUUID().toString());
                        }

                        OrderStepsToComplete orderStepsToComplete = new OrderStepsToComplete();

                        orderStepsToComplete.setStepId(step.getId());
                        orderStepsToComplete.setStepRealId(step.getId());
                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setEmployee(null);
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.NOT_STARTED);
                        orderStepsToComplete.setOrderProducts(prod);
                        orderStepsToComplete.setUuId(step.getUuId());

                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(0L);



                        steps.add(orderStepsToComplete);

                    }


                    if(prod.getOrderSteps() == null){
                        prod.setOrderSteps(steps);
                    }
                    else {
                        prod.getOrderSteps().addAll(steps);
                    }

                    orderRepository.save(newOrder);




                }

                else{
                    List<OrderStepsToComplete> steps = new ArrayList<>();
                    for(var step : prod.getCustomProduct().getProductFinishSteps()){


                        Long orderStepId =
                                orderStepsToCompleteRepository.getOrderStepsToComplete(
                                        prod.getId(),
                                        step.getUuId()
                                );

                        if (step.getUuId() == null) {
                            step.setUuId(UUID.randomUUID().toString());
                        }

                        if (orderStepId == null) {

                            OrderStepsToComplete newStep = new OrderStepsToComplete();

                            newStep.setStepId(step.getId());
                            newStep.setStepRealId(step.getId());
                            newStep.setStepName(step.getStepName());
                            newStep.setStepDescription(step.getStepDescription());
                            newStep.setEmployee(null);
                            newStep.setProductFinishStepStatus(ProductFinishStepStatus.NOT_STARTED);
                            newStep.setOrderProducts(prod);
                            newStep.setUuId(step.getUuId());

                            newStep.setStepsNeeded(prod.getAmountOfProduct());
                            newStep.setStepsCompleted(0L);

                            if (prod.getOrderSteps() == null) {
                                prod.setOrderSteps(new ArrayList<>());
                            }

                            prod.getOrderSteps().add(newStep);

                            continue;
                        }

                        OrderStepsToComplete orderStepsToComplete = orderStepsToCompleteRepository.findById(orderStepId).orElseThrow();

                        orderStepsToComplete.setStepName(step.getStepName());
                        orderStepsToComplete.setStepDescription(step.getStepDescription());
                        orderStepsToComplete.setProductFinishStepStatus(ProductFinishStepStatus.IN_PROGRESS);
                        orderStepsToComplete.setStepsNeeded(prod.getAmountOfProduct());
                        orderStepsToComplete.setStepsCompleted(orderStepsToComplete.getStepsCompleted() < prod.getAmountOfProduct() ?  orderStepsToComplete.getStepsCompleted() :  prod.getAmountOfProduct());



                        steps.add(orderStepsToComplete);


                    }


                    if(prod.getOrderSteps() != null) {
                        prod.getOrderSteps().addAll(steps);
                    }
                    orderRepository.save(newOrder);
                }
            }







        }












    }



    public void checkModifiedOrders(Long orderId, Orders oldOrder) {

        // order possibillity checks

        checkIfOrderDoesntTakeTooMuchSupply(orderId,oldOrder);
        checkIfOrderPossible(orderId,oldOrder);



        Orders newOrder = orderRepository.findById(orderId).orElseThrow();




        // check if order has new items
        for(var productNew : newOrder.getProductsData()) {


            if(productNew.getProductMultiple() != null && productNew.getProduct() != null){

                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProductMultiple() != null && p.getProductMultiple().getId().equals(productNew.getProductMultiple().getId()))
                        .findFirst()
                        .orElse(null);

                if (productOld == null) {
                    System.out.println("found added product multi");

                    // manually set stock product
                    if (productNew.getProductMultiple().isStockCalculatedManually()) {

                        ProductMultiple manuallySetProduct = multipleProductRepository.findById(productNew.getProductMultiple().getId()).orElseThrow();

                        Long productStock = manuallySetProduct.getStockQuantity();
                        Long takenProductCount = productNew.getAmountOfProduct();

                        Long stock = productStock - takenProductCount;

                        manuallySetProduct.setStockQuantity(stock);

                        multipleProductRepository.save(manuallySetProduct);

                        continue;
                    }

                    // normal product type stock is set according to material stock
                    for (var material : productNew.getProductMultiple().getMaterials()) {

                        Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                        Long materialStock = newlyAddedProductsMaterial.getInStock();
                        Long takenProductCount = productNew.getAmountOfProduct();
                        Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                        Long stock = materialStock - (takenProductCount * amountMaterialNeededForOneProduct);

                        Long reserved = newlyAddedProductsMaterial.getReserved();

                        newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                        newlyAddedProductsMaterial.setInStock(stock);

                        materialRepository.save(newlyAddedProductsMaterial);


                        // check if order is getting new value
                        logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);



                    }


                }


            }

            if(productNew.getProductMultiple() == null && productNew.getProduct() != null){


                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getProduct() != null && p.getProduct().getId().equals(productNew.getProduct().getId()))
                        .findFirst()
                        .orElse(null);


                if (productOld == null) {


                    System.out.println("found added product");

                    if (productNew.getProduct().isStockCalculatedManually()) {

                        Product manuallySetProduct = productRepository.findById(productNew.getProduct().getId()).orElseThrow();

                        Long productStock = manuallySetProduct.getStockQuantity();
                        Long takenProductCount = productNew.getAmountOfProduct();

                        Long stock = productStock - takenProductCount;

                        manuallySetProduct.setStockQuantity(stock);

                        productRepository.save(manuallySetProduct);

                        continue;
                    }


                    for (var material : productNew.getProduct().getMaterials()) {




                        Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                        Long materialStock = newlyAddedProductsMaterial.getInStock();
                        Long takenProductCount = productNew.getAmountOfProduct();
                        Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                        Long stock = materialStock - (takenProductCount * amountMaterialNeededForOneProduct);

                        Long reserved = newlyAddedProductsMaterial.getReserved();

                        newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                        newlyAddedProductsMaterial.setInStock(stock);

                        materialRepository.save(newlyAddedProductsMaterial);


                        // check if order is getting new value
                        logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);



                    }


                }


            }

            if(productNew.getProductMultiple() == null && productNew.getProduct() == null){


                OrderProducts productOld = oldOrder.getProductsData()
                        .stream()
                        .filter(p -> p.getCustomProduct() != null && p.getCustomProduct().getId().equals(productNew.getCustomProduct().getId()))
                        .findFirst()
                        .orElse(null);


                if (productOld == null) {


                    System.out.println("found added custom product");

                    for (var material : productNew.getCustomProduct().getMaterials()) {




                        Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                        Long materialStock = newlyAddedProductsMaterial.getInStock();
                        Long takenProductCount = productNew.getAmountOfProduct();
                        Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                        Long stock = materialStock - (takenProductCount * amountMaterialNeededForOneProduct);

                        Long reserved = newlyAddedProductsMaterial.getReserved();

                        newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                        newlyAddedProductsMaterial.setInStock(stock);

                        materialRepository.save(newlyAddedProductsMaterial);


                        logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);



                    }


                }
            }



        }

        System.out.println("cehck modidddddddddd");
        System.out.println("old order");

        for(var productOld : oldOrder.getProductsData()) {
            System.out.println(productOld);
        }
        System.out.println("new order");
        for(var productOld : newOrder.getProductsData()) {
            System.out.println(productOld);
        }
        System.out.println("cehck modidddddddddd");

            // check if product was removed
            for(var productOld : oldOrder.getProductsData()) {

                System.out.println("Cheking if items been removed");

                if(productOld.getProductMultiple() != null){

                    System.out.println("Checking the multi variant");

                    OrderProducts productNew = newOrder.getProductsData()
                            .stream()
                            .filter(p -> p.getProductMultiple() != null && p.getProductMultiple().getId().equals(productOld.getProductMultiple().getId()))
                            .findFirst()
                            .orElse(null);

                    if (productNew == null) {

                        System.out.println("found multi removed product");

                        if (productOld.getProductMultiple().isStockCalculatedManually()) {

                            Product manuallySetProduct = productRepository.findById(productOld.getProductMultiple().getId()).orElseThrow();

                            Long productStock = manuallySetProduct.getStockQuantity();
                            Long takenProductCount = productOld.getAmountOfProduct();

                            Long stock = productStock + takenProductCount;

                            manuallySetProduct.setStockQuantity(stock);

                            productRepository.save(manuallySetProduct);

                            continue;
                        }


                        for (var material : productOld.getProductMultiple().getMaterials()) {


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long takenProductCount = productOld.getAmountOfProduct();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long stock = materialStock + (takenProductCount * amountMaterialNeededForOneProduct);


                            // remove material reserve decrease it

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            // check if order is getting new value
                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);


                        }


                    }


                }

                if(productOld.getProduct() != null){

                    System.out.println("Checking the normal product");

                    OrderProducts productNew = newOrder.getProductsData()
                            .stream()
                            .filter(p -> p.getProduct()!=null && p.getProduct().getId().equals(productOld.getProduct().getId()))
                            .findFirst()
                            .orElse(null);

                    if (productNew == null) {

                        System.out.println("found removed product");

                        if (productOld.getProduct().isStockCalculatedManually()) {

                            Product manuallySetProduct = productRepository.findById(productOld.getProduct().getId()).orElseThrow();

                            Long productStock = manuallySetProduct.getStockQuantity();
                            Long takenProductCount = productOld.getAmountOfProduct();

                            Long stock = productStock + takenProductCount;

                            manuallySetProduct.setStockQuantity(stock);

                            productRepository.save(manuallySetProduct);

                            continue;
                        }


                        for (var material : productOld.getProduct().getMaterials()) {


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long takenProductCount = productOld.getAmountOfProduct();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long stock = materialStock + (takenProductCount * amountMaterialNeededForOneProduct);


                            // remove material reserve decrease it

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            // check if order is getting new value
                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);


                        }


                    }


                }

                if(productOld.getCustomProduct() != null){

                    System.out.println("Checking custom product");

                    OrderProducts productNew = newOrder.getProductsData()
                            .stream()
                            .filter(p -> p.getCustomProduct() != null && p.getCustomProduct().getId().equals(productOld.getCustomProduct().getId()))
                            .findFirst()
                            .orElse(null);

                    if (productNew == null) {

                        System.out.println("found removed custom product");

                        for (var material : productOld.getCustomProduct().getMaterials()) {


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long takenProductCount = productOld.getAmountOfProduct();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long stock = materialStock + (takenProductCount * amountMaterialNeededForOneProduct);


                            // remove material reserve decrease it

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);


                        }


                    }

                }




            }







            // check if order was modified like value was set from 5 to 10
                for(var productNew : newOrder.getProductsData()) {



                    if(productNew.getProductMultiple() != null && productNew.getProduct() != null){


                        OrderProducts productOld = oldOrder.getProductsData()
                                .stream()
                                .filter(p -> p.getProductMultiple() != null && p.getProductMultiple().getId().equals(productNew.getProductMultiple().getId()))
                                .findFirst()
                                .orElse(null);


                        Long oldAmountTaken = 0L;

                        if(productOld == null){
                            System.out.println("Product is new but it was fixed my other method skipped");
                            continue;
                        }

                        oldAmountTaken = productOld.getAmountOfProduct();


                        if(productNew.getAmountOfProduct().equals(oldAmountTaken)){
                            System.out.println("found product which was not modified skiped");
                            continue;
                        }


                        if(productNew.getProductMultiple().isStockCalculatedManually()){

                            Long newAmountTaken = productNew.getAmountOfProduct();


                            ProductMultiple manuallySetProduct = multipleProductRepository.findById(productOld.getProductMultiple().getId()).orElseThrow();
                            Long productStock = manuallySetProduct.getStockQuantity();


                            Long stock = productStock + (oldAmountTaken - newAmountTaken);



                            manuallySetProduct.setStockQuantity(stock);

                            multipleProductRepository.save(manuallySetProduct);


                            continue;
                        }



                        for(var material : productNew.getProductMultiple().getMaterials()) {

                            Long newAmountTaken = productNew.getAmountOfProduct();


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long amountTakenDifference = oldAmountTaken - newAmountTaken;



                            System.out.println("old amount taken " + oldAmountTaken);
                            System.out.println("New amount taken " + newAmountTaken);

                            Long stock = materialStock + (amountTakenDifference * amountMaterialNeededForOneProduct);

                            // remove or add  material reserve

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));


                            System.out.println("Reserved " +  reserved);

                            System.out.println("material stock was " + materialStock);
                            System.out.println("material stock new " + stock);


                            System.out.println("Diff " + (materialStock - stock));


                            System.out.println("New reserve " + (reserved + (materialStock - stock)));









                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);

                        }




                    }

                    if(productNew.getProductMultiple() == null && productNew.getProduct() != null){
                        OrderProducts productOld = oldOrder.getProductsData()
                                .stream()
                                .filter(p -> p.getProduct() != null && p.getProduct().getId().equals(productNew.getProduct().getId()))
                                .findFirst()
                                .orElse(null);


                        Long oldAmountTaken = 0L;

                        if(productOld == null){
                            System.out.println("Product is new but it was fixed my other method skipped");
                            continue;
                        }

                        oldAmountTaken = productOld.getAmountOfProduct();


                        if(productNew.getAmountOfProduct().equals(oldAmountTaken)){
                            System.out.println("found product which was not modified skiped");
                            continue;
                        }


                        if(productNew.getProduct().isStockCalculatedManually()){

                            Long newAmountTaken = productNew.getAmountOfProduct();


                            Product manuallySetProduct = productRepository.findById(productOld.getProduct().getId()).orElseThrow();
                            Long productStock = manuallySetProduct.getStockQuantity();


                            Long stock = productStock + (oldAmountTaken - newAmountTaken);



                            manuallySetProduct.setStockQuantity(stock);

                            productRepository.save(manuallySetProduct);


                            continue;
                        }



                        for(var material : productNew.getProduct().getMaterials()) {

                            Long newAmountTaken = productNew.getAmountOfProduct();


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long amountTakenDifference = oldAmountTaken - newAmountTaken;

                            Long stock = materialStock + (amountTakenDifference * amountMaterialNeededForOneProduct);

                            // remove or add  material reserve

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));




                            System.out.println("Reserved " +  reserved);

                            System.out.println("material stock was " + materialStock);
                            System.out.println("material stock new " + stock);


                            System.out.println("Diff " + (materialStock - stock));


                            System.out.println("New reserve " + (reserved + (materialStock - stock)));



                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);

                        }



                    }

                    if(productNew.getProductMultiple() == null && productNew.getProduct() == null){
                        OrderProducts productOld = oldOrder.getProductsData()
                                .stream()
                                .filter(p -> p.getCustomProduct() != null && p.getCustomProduct().getId().equals(productNew.getCustomProduct().getId()))
                                .findFirst()
                                .orElse(null);


                        Long oldAmountTaken = 0L;

                        if(productOld == null){
                            System.out.println("Product is new but it was fixed my other method skipped");
                            continue;
                        }

                        oldAmountTaken = productOld.getAmountOfProduct();


                        if(productNew.getAmountOfProduct().equals(oldAmountTaken)){
                            System.out.println("found product which was not modified skiped");
                            continue;
                        }

                        for(var material : productNew.getCustomProduct().getMaterials()) {

                            Long newAmountTaken = productNew.getAmountOfProduct();


                            Materials newlyAddedProductsMaterial = materialRepository.findById(material.getMaterials().getId()).orElseThrow();
                            Long materialStock = newlyAddedProductsMaterial.getInStock();
                            Long amountMaterialNeededForOneProduct = material.getAmountUsed();

                            Long amountTakenDifference = oldAmountTaken - newAmountTaken;

                            Long stock = materialStock + (amountTakenDifference * amountMaterialNeededForOneProduct);

                            // remove or add  material reserve

                            Long reserved = newlyAddedProductsMaterial.getReserved();

                            newlyAddedProductsMaterial.setReserved(reserved + (materialStock - stock));




                            System.out.println("Reserved " +  reserved);

                            System.out.println("material stock was " + materialStock);
                            System.out.println("material stock new " + stock);


                            System.out.println("Diff " + (materialStock - stock));


                            System.out.println("New reserve " + (reserved + (materialStock - stock)));



                            newlyAddedProductsMaterial.setInStock(stock);

                            materialRepository.save(newlyAddedProductsMaterial);

                            logic.materialMovementTracker(newOrder.getUser().getId(),newOrder.getId(), material.getMaterials().getId(), materialStock, stock);

                        }
                    }


                }


        for(var productNew : newOrder.getProductsData()) {
            // check if custom product material count changed
            if (productNew.getProductMultiple() == null && productNew.getProduct() == null) {

                System.out.println("HOW MUCH MATERIAL TAKENNNNNNNNNNNNNNNNNNNNNN");

                for (var material : productNew.getCustomProduct().getMaterials()) {

                    OrderProducts productOld = oldOrder.getProductsData()
                            .stream()
                            .filter(p -> p.getCustomProduct() != null && p.getCustomProduct().getUuid().equals(productNew.getCustomProduct().getUuid()))
                            .findFirst()
                            .orElse(null);


                    if(productOld != null) {

                        for (var oldMats : productOld.getCustomProduct().getMaterials()) {
                            if (oldMats.getMaterials().getId().equals(material.getMaterials().getId())) {
                                System.out.println(material.getMaterials().getMaterialName());

                                System.out.println(material.getAmountUsed());
                                System.out.println(oldMats.getAmountUsed());

                                Long difference = material.getAmountUsed() - oldMats.getAmountUsed();
                                System.out.println(difference);


                                if (difference == 0){
                                    System.out.println("Non modified material amount");
                                    continue;
                                }
                                // added more material
                                if(difference > 0){
                                    System.out.println("Added amount");

                                }
                                // removed some material
                                else{
                                    System.out.println("Removed material amount");

                                }

                            }


                        }
                    }
                    else{
                        continue;
                    }

                }


            }
        }





        }



        // ===================================== CHECK PRIORITY =======================================================================
    public void checkPriority(CustomUserDetails user, boolean checkAll) {

        // ============================================================
        // CHECK ONLY THE CURRENT USER
        // ============================================================

        if (!checkAll) {

            Long id;

            if (user.getRole().equals(Role.EMPLOYEE)) {

                Long employeeId = employeeRepository.employeeId(user.getId());

                Employee employee = employeeRepository
                        .findById(employeeId)
                        .orElseThrow();

                id = employee.getUser().getId();

            } else {

                id = user.getId();
            }

            System.out.println("Starting the priority check");

            orderRepository.checkThePriority(id);

            System.out.println("Finished the priority check");

            return;
        }


        // ============================================================
        // CHECK ALL USERS
        // ============================================================

        List<User> users = userRepository.findAll();


        // First update priorities for every user
        for (User currentUser : users) {

            orderRepository.checkThePriority(
                    currentUser.getId()
            );
        }


        // ============================================================
        // FIND ORDERS AND SEND EMAILS
        // ============================================================

        for (User currentUser : users) {

            List<Orders> orders =
                    orderRepository.findOrdersThatNeedToBeDone(
                            currentUser.getId()
                    );


            // Nothing to notify about
            if (orders.isEmpty()) {
                continue;
            }


            String emailContent = gmailHTML.buildPriorityEmail(orders);

            String userEmail =
                    currentUser.getGmail();

            long orderCount =
                    orders.size();


            // Copy values before async execution
            CompletableFuture.runAsync(() ->
                    emailSenderContoller.stockWarning(
                            userEmail,
                            emailContent,
                            orderCount
                    )
            );
        }
    }




    public void addRemoveChangeReserveStock(Long orderId, boolean modifyStock, boolean reAddStock){

        // addreserveback is return stock to material
        // readdstock means take order spin thru its material and just take the stock out and return to the reserve just reverse


        // if modifyStock is false means i dont want the reserved amount to be returned to storage just remove the reserve
        // if modifyStock is true means i want reserve to be reverted and the reverted stock to be back inside the storage
        // if reAddStock is false just do all normale if its true means reverse all actions means remove stock and re-add the reserve

        int operator = 1;

        if(reAddStock){
            operator = -1;
        }

        Orders order = orderRepository.findById(orderId).orElseThrow();

        for(var products : order.getProductsData()){

            if(products.getProductMultiple() != null){

                ProductMultiple productMultiple = multipleProductRepository.findById(products.getProductMultiple().getId()).orElseThrow();


                // return stock to the manually managed ones
                if(productMultiple.isStockCalculatedManually()){

                    if(modifyStock) {
                        Long takenStock = products.getAmountOfProduct();
                        Long remainingStock = productMultiple.getStockQuantity();

                        productMultiple.setStockQuantity(remainingStock + takenStock * operator);
                        multipleProductRepository.save(productMultiple);
                    }
                    continue;
                }

                // return material stock and remove the reserve
                for(var materials : productMultiple.getMaterials()){

                    Long amountOfProduct = products.getAmountOfProduct();
                    Long amountOfMaterialNeeded = materials.getAmountUsed();

                    Long howMuchProductToReturn = amountOfProduct * amountOfMaterialNeeded;

                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();
                    Long stock = material.getInStock();

                    material.setReserved(material.getReserved() - howMuchProductToReturn * operator);

                    if(modifyStock) {
                        material.setInStock(material.getInStock() + howMuchProductToReturn * operator);

                        logic.materialMovementTracker(material.getUser().getId(), orderId, material.getId(), stock, material.getInStock());
                    }
                    materialRepository.save(material);
                }

            }


            if(products.getProductMultiple() == null && products.getProduct() != null){

                Product product = productRepository.findById(products.getProduct().getId()).orElseThrow();


                // return stock to the manually managed ones
                if(product.isStockCalculatedManually()){

                    if(modifyStock) {
                        Long takenStock = products.getAmountOfProduct();
                        Long remainingStock = product.getStockQuantity();

                        product.setStockQuantity(remainingStock + takenStock * operator);
                        productRepository.save(product);
                    }
                    continue;
                }

                // return material stock and remove the reserve
                for(var materials : product.getMaterials()){

                    Long amountOfProduct = products.getAmountOfProduct();
                    Long amountOfMaterialNeeded = materials.getAmountUsed();

                    Long howMuchProductToReturn = amountOfProduct * amountOfMaterialNeeded;

                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();
                    Long stock = material.getInStock();

                    material.setReserved(material.getReserved() - howMuchProductToReturn * operator);

                    if(modifyStock) {
                        material.setInStock(material.getInStock() + howMuchProductToReturn * operator);

                        logic.materialMovementTracker(material.getUser().getId(), orderId, material.getId(), stock, material.getInStock());
                    }
                    materialRepository.save(material);
                }

            }

            if(products.getCustomProduct() != null){
                for(var materials : products.getCustomProduct().getMaterials()){

                    Long amountOfProduct = products.getAmountOfProduct();
                    Long amountOfMaterialNeeded = materials.getAmountUsed();

                    Long howMuchProductToReturn = amountOfProduct * amountOfMaterialNeeded;

                    Materials material = materialRepository.findById(materials.getMaterials().getId()).orElseThrow();
                    Long stock = material.getInStock();

                    material.setReserved(material.getReserved() - howMuchProductToReturn * operator);

                    if(modifyStock) {
                        material.setInStock(material.getInStock() + howMuchProductToReturn * operator);

                         logic.materialMovementTracker(material.getUser().getId(), orderId, material.getId(), stock, material.getInStock());
                    }
                    materialRepository.save(material);
                }
            }



        }


    }






        }




//        for (var oldProduct : oldOrder.getProductsData()) {
//
//
//
//            OrderProducts newProduct = newOrder.getProductsData()
//                    .stream()
//                    .filter(p -> p.getProduct().getId()
//                            .equals(oldProduct.getProduct().getId()))
//                    .findFirst()
//                    .orElse(null);
//
//
//
//            if (newProduct == null) {
//
//
//
//                for (var oldMaterial : oldProduct.getProduct().getMaterials()) {
//
//                    if (oldProduct.getProduct().isStockCalculatedManually()) {
//
//                        Long stockWas = oldProduct.getAmountOfProduct();
//
//                        Product getManuallySetProduct = productRepository.findById(oldProduct.getProduct().getId()).orElseThrow();
//
//                        getManuallySetProduct.setStockQuantity(getManuallySetProduct.getStockQuantity() + stockWas);
//
//                        productRepository.save(getManuallySetProduct);
//
//
//                        continue;
//                    }
//
//
//
//                    Materials materials = materialRepository.findById(oldMaterial.getMaterials().getId()).orElseThrow();
//
//                    Long returnedResources = oldMaterial.getAmountUsed() * oldProduct.getAmountOfProduct();
//
//                    materials.setInStock(materials.getInStock() + returnedResources);
//
//                    materialRepository.save(materials);
//
//
//                }
//                }
//
//            }
//
//
//
//
//
//
//        for (var newProduct : newOrder.getProductsData()) {
//
//            if (newProduct.getProduct().isStockCalculatedManually()) {
//                continue;
//            }
//
//
//            Long before = 0L;
//            Long after = 0L;
//
//            Long recourcesRequired = 0L;
//
//
//
//            OrderProducts oldProducts = oldOrder.getProductsData()
//                    .stream()
//                    .filter(p -> p.getProduct().getId().equals(newProduct.getProduct().getId()))
//                    .findFirst()
//                    .orElse(null);
//
//
////            boolean exists = oldOrder.getProductsData()
////                    .stream()
////                    .anyMatch(p-> p.getProduct().getId().equals(newProduct.getProduct().getId()));
//
//
//
//
//
//            if (oldProducts != null) {
//
//                before = oldProducts.getAmountOfProduct();
//                after = newProduct.getAmountOfProduct();
//
//
//            }
//
//            // !exists
//            if (oldProducts == null) {
//
//
//                if (newProduct.getProduct().isStockCalculatedManually()) {
//                    continue;
//                }
//
//                Long newRecource = 0L;
//                Long countOfProduct = 0L;
//
//                Materials newlyAddedMaterial = materialRepository.findById(newProduct.getProduct().getId()).orElseThrow();
//
//                    newRecource = newProduct.getProduct().getMaterials()
//                            .stream()
//                            .filter(p->p.getId().equals(newlyAddedMaterial.getId()))
//                            .map(ProductMaterials::getAmountUsed)
//                            .findFirst()
//                            .orElse(0L);
//
//                countOfProduct = newProduct.getAmountOfProduct();
//
//                newlyAddedMaterial.setInStock(newlyAddedMaterial.getInStock() - (newRecource*countOfProduct) );
//
//
//                materialRepository.save(newlyAddedMaterial);
//
//            }
//
//
//            if (oldProducts != null && oldProducts.getProduct().getMaterials() != null) {
//            for (var newMaterial : newProduct.getProduct().getMaterials()) {
//
//                ProductMaterials oldMaterial = oldProducts.getProduct().getMaterials()
//                        .stream()
//                        .filter(p -> p.getMaterials().getId().equals(newMaterial.getMaterials().getId()))
//                        .findFirst()
//                        .orElse(null);
//
//
//                if (oldMaterial != null) {
//
//                    recourcesRequired = newMaterial.getAmountUsed();
//
//                    Materials material = materialRepository.findById(newMaterial.getMaterials().getId()).orElseThrow();
//
//                    Long value = before * recourcesRequired - after * recourcesRequired;
//
//
//                    material.setInStock(material.getInStock() + value);
//                    materialRepository.save(material);
//
//
//                    System.out.println(
//                            newMaterial.getMaterials().getMaterialName()
//                                    + " OLD: " + before
//                                    + " NEW: " + after
//                    );
//
//
//                }
//            }
//
//            }
//        }
























