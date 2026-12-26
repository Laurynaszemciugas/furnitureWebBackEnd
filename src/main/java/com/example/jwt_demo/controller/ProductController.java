package com.example.jwt_demo.controller;


import com.example.jwt_demo.Common.*;
import com.example.jwt_demo.DTOS.Client.*;
import com.example.jwt_demo.DTOS.Common.GraphDataLongValue;
import com.example.jwt_demo.DTOS.Common.GraphDataStringValue;
import com.example.jwt_demo.DTOS.Common.MiniStatHolder;
import com.example.jwt_demo.DTOS.Common.ReportMiniStatHolder;
import com.example.jwt_demo.DTOS.Order.OrderAddProducts;
import com.example.jwt_demo.DTOS.Product.ProductLowStockList;
import com.example.jwt_demo.DTOS.Product.ProductPerformanceReport;
import com.example.jwt_demo.DTOS.Product.ProductReportPieChart;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Entity.ProductJoin.ProductFinishSteps;
import com.example.jwt_demo.Entity.ProductJoin.ProductMaterials;
import com.example.jwt_demo.Entity.ProductJoin.UserFavoriteProducts;
import com.example.jwt_demo.Enums.*;
import com.example.jwt_demo.DTOS.Product.ProductFeedModel;
import com.example.jwt_demo.FilterDTO.Clients.ClientProductsFilter;
import com.example.jwt_demo.FilterDTO.Prodcut.ProductFilterHolder;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.repository.*;
import com.example.jwt_demo.security.CustomUserDetails;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.*;

@RestController
@RequestMapping("/api/product")
public class ProductController {

    @Autowired
    ProductRepository productRepository;

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    Common common;

    @Autowired
    Logic logic;

    @Autowired
    ProvidedDataChecker providedDataChecker;

    @Autowired
    DatabaseChecks databaseChecks;

    @Autowired
    ActionTrackerRepository actionTrackerRepository;

    @Autowired
    ProductMaterialRepository productMaterialRepository;

    @Autowired
    ActionMaker actionMaker;

    @Autowired
    ConvertImages convertImages;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    OrderStepsToCompleteRepository orderStepsToCompleteRepository;

    @Autowired
    ProductFinishStepsRepository productFinishStepsRepository;

    @Autowired
    UserFavoriteProductsRepository userFavoriteProductsRepository;

    @Autowired
    CustomProductRepository customProductRepository;



    @GetMapping("/getProduct/{id}")
    public ResponseEntity<Product> getProduct(@PathVariable Long id) {


        Product product = productRepository.findById(id).orElseThrow();

        if(product.getMultipleItems()){
        for(var s : new ArrayList<>(product.getProductMultiples())){
            if(s.getStatus().equals(Status.Disabled)){
                product.getProductMultiples().remove(s);
            }
        }
        }


        return ResponseEntity.ok(product);



    }





    @Transactional
    @PostMapping("/saveProduct")
    public ResponseEntity<ErrorResponse> saveProduct(@RequestBody Product product){

        CustomUserDetails user = common.getUserData();



        User currentUser = userRepository.findById(user.getId()).orElseThrow();



        System.out.println("Processing incoming product save request...");

        Product cleanProduct = new Product();

        cleanProduct.setUuid(UUID.randomUUID().toString());

        cleanProduct.setId(product.getId());
        cleanProduct.setProductName(product.getProductName());
        cleanProduct.setSku(product.getSku());
        cleanProduct.setDescription(product.getDescription());
        cleanProduct.setPrice(product.getPrice());
        cleanProduct.setDiscount(product.getDiscount());
        cleanProduct.setMaterialCost(product.getMaterialCost());
        cleanProduct.setStockQuantity(product.getStockQuantity());
        cleanProduct.setLowStockThreshold(product.getLowStockThreshold());
        cleanProduct.setCategory(product.getCategory());
        cleanProduct.setStatus(product.getStatus());
        cleanProduct.setVisibility(product.getVisibility());
        cleanProduct.setUser(product.getUser());
        cleanProduct.setCreated(product.getCreated());
        cleanProduct.setUser(currentUser);
        cleanProduct.setStockCalculatedManually(product.isStockCalculatedManually());
        cleanProduct.setMultipleItems(product.getMultipleItems());

        if(product.getColor() == null){
            cleanProduct.setColor("white");
        }
        else{
            cleanProduct.setColor(product.getColor());
        }

        if (product.getTags() != null) {
            cleanProduct.getTags().clear();
            for (var tag : product.getTags()) {
                tag.setProduct(cleanProduct);
                tag.setUser(currentUser);
                cleanProduct.getTags().add(tag);
            }
        }



        if (product.getImages() != null) {
            for (var img : product.getImages()) {
                img.setProduct(cleanProduct);
                try {
                    img.setImageUrl(convertImages.saveImage(img.getImageData(), img.getImageUrl()));
                    img.setImageData(null);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                cleanProduct.getImages().add(img);
            }
        }

        if (product.getMaterials() != null) {
            cleanProduct.getMaterials().clear();
            for (var mat : product.getMaterials()) {


                if(mat.getAmountUsed() <= 0){
                    throw new ValidationException("Taken material amount cannot be 0 " , Warnings.ERROR );
                }

                ProductMaterials newMat = new ProductMaterials();

                Materials usedMaterial =
                        materialRepository.findByMaterialName(mat.getId(), user.getId());

                newMat.setMaterials(usedMaterial);
                newMat.setUnitPrice(usedMaterial.getUnitPrice());
                newMat.setAmountUsed(mat.getAmountUsed());

                newMat.setProduct(cleanProduct);
                newMat.setUser(currentUser);
                cleanProduct.getMaterials().add(newMat);
            }
        }

        if (product.getExtraDetails() != null) {
            cleanProduct.getExtraDetails().clear();
            for (var detail : product.getExtraDetails()) {
                detail.setProduct(cleanProduct);
                detail.setUser(currentUser);
                cleanProduct.getExtraDetails().add(detail);
            }
        }

        if (product.getComments() != null) {
            cleanProduct.getComments().clear();
            for (var comment : product.getComments()) {
                comment.setProduct(cleanProduct);
                cleanProduct.getComments().add(comment);
            }
        }

        // Replace main-product finishing steps.
        if (product.getSteps() != null) {
            cleanProduct.getSteps().clear();

            for (var incomingStep : product.getSteps()) {


                System.out.println("ba");
                System.out.println(incomingStep.getId());

                if(incomingStep.getId() != null){

                    ProductFinishSteps productFinishSteps = productFinishStepsRepository.findById(incomingStep.getId()).orElseThrow();
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    cleanProduct.getSteps().add(productFinishSteps);


                }
                else{

                    ProductFinishSteps productFinishSteps = new ProductFinishSteps();
                    productFinishSteps.setProduct(cleanProduct);
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setUuId(UUID.randomUUID().toString());
                    cleanProduct.getSteps().add(productFinishSteps);

                }




            }
        }

        System.out.println(product.getComments());

        productRepository.save(cleanProduct);

        databaseChecks.calculateProductsStock(user.getId(),false);

        actionMaker.makeAction(String.format("product %s was saved successfully",cleanProduct.getProductName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Product_Created);


        return ResponseEntity.ok(new ErrorResponse(String.format("product %s was saved successfully",cleanProduct.getProductName()), Warnings.OK));
    }







    @PostMapping("/addNewMultipleProduct")
    public ResponseEntity<ErrorResponse> saveMultipleProducts(@RequestBody Product product) {



        CustomUserDetails user = common.getUserData();
        User currentUser = userRepository.findById(user.getId()).orElseThrow();

        Product cleanProduct = new Product();



        // Main product fields
        cleanProduct.setUuid(UUID.randomUUID().toString());
        cleanProduct.setId(null);
        cleanProduct.setProductName(product.getProductName());
        cleanProduct.setSku(product.getSku());
        cleanProduct.setDescription(product.getDescription());
        cleanProduct.setPrice(product.getPrice());
        cleanProduct.setDiscount(product.getDiscount());
        cleanProduct.setMaterialCost(product.getMaterialCost());
        cleanProduct.setStockQuantity(0L);
        cleanProduct.setLowStockThreshold(0L);
        cleanProduct.setCategory(product.getCategory());
        cleanProduct.setStatus(Status.Enabled);
        cleanProduct.setVisibility(Visibility.Visible);
        cleanProduct.setCreated(product.getCreated());
        cleanProduct.setStockCalculatedManually(product.isStockCalculatedManually());
        cleanProduct.setUser(currentUser);
        cleanProduct.setProductName(product.getProductName());


        cleanProduct.setMultipleItems(true);




//        boolean mainFound = false;
//        for(var s : product.getProductMultiples()){
//
//
//
//            if (s.getImages() != null) {
//                for (var img : s.getImages()) {
//
//
//                    if(img.getImageLogic().equals(ImageLogic.Main)) {
//
//                        ProductImageData image = new ProductImageData();
//                        image.setProduct(cleanProduct);
//
//                        if(mainFound) {
//                            image.setImageLogic(ImageLogic.NonMain);
//                        }
//
//                        else{
//                            image.setImageLogic(ImageLogic.Main);
//                            mainFound = true;
//                        }
//                        img.setProduct(cleanProduct);
//                        try {
//                            image.setImageUrl(convertImages.saveImage(img.getImageData(), img.getImageUrl()));
//                            image.setImageData(null);
//                        } catch (IOException e) {
//                            throw new RuntimeException(e);
//                        }
//                        cleanProduct.getImages().add(image);
//                    }
//                }
//            }
//
//        }





        // Tags belong to the main product
        if (product.getTags() != null) {
            for (var tag : product.getTags()) {
                tag.setProduct(cleanProduct);
                tag.setUser(currentUser);
                cleanProduct.getTags().add(tag);
            }
        }

        // Specifications belong to the main product
        if (product.getExtraDetails() != null) {
            for (var detail : product.getExtraDetails()) {
                System.out.println("multi");
                System.out.println(detail.getSpecTypes());
                detail.setProduct(cleanProduct);
                detail.setUser(currentUser);
                cleanProduct.getExtraDetails().add(detail);
            }
        }

        if (product.getSteps() != null) {
            cleanProduct.getSteps().clear();

            for (var incomingStep : product.getSteps()) {

                if(incomingStep.getId() != null){

                    ProductFinishSteps productFinishSteps = productFinishStepsRepository.findById(incomingStep.getId()).orElseThrow();
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    cleanProduct.getSteps().add(productFinishSteps);

                }
                else{

                    ProductFinishSteps productFinishSteps = new ProductFinishSteps();
                    productFinishSteps.setProduct(cleanProduct);
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setUuId(UUID.randomUUID().toString());
                    cleanProduct.getSteps().add(productFinishSteps);


                }




            }
        }






        List<ProductMultiple> multiples = new ArrayList<>();
        for(var s : product.getProductMultiples()){

            ProductMultiple prod = new ProductMultiple();
            prod.setProduct(cleanProduct);
            prod.setUser(currentUser);

            // Main product fields
            prod.setUuid(UUID.randomUUID().toString());
            prod.setId(null);
            prod.setProductName(s.getProductName());
            prod.setSku(s.getSku());
            prod.setDescription(s.getDescription());
            prod.setPrice(s.getPrice());
            prod.setDiscount(s.getDiscount());
            prod.setMaterialCost(s.getMaterialCost());
            prod.setStockQuantity(s.getStockQuantity());
            prod.setLowStockThreshold(s.getLowStockThreshold());
            prod.setCategory(s.getCategory());
            prod.setStatus(s.getStatus());
            prod.setVisibility(s.getVisibility());
            prod.setCreated(s.getCreated());
            prod.setStockCalculatedManually(s.isStockCalculatedManually());
            prod.setUser(currentUser);

            if(product.getColor() == null){
                prod.setColor("white");
            }
            else{
                prod.setColor(product.getColor());
            }



            if (s.getImages() != null) {
                for (var img : s.getImages()) {
                    img.setProduct(cleanProduct);
                    try {
                        img.setImageUrl(convertImages.saveImage(img.getImageData(), img.getImageUrl()));
                        img.setProductMultiple(prod);
                        img.setProduct(cleanProduct);
                        img.setImageData(null);
                        img.setUser(currentUser);
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                    prod.getImages().add(img);
                }
            }

            if (s.getMaterials() != null) {
                for (var incomingMaterial : s.getMaterials()) {

                    ProductMaterials mats = new ProductMaterials();

                    mats.setNameForRefrence(
                            incomingMaterial.getNameForRefrence());
                    mats.setNewMaterial(incomingMaterial.isNewMaterial());
                    mats.setAmountUsed(incomingMaterial.getAmountUsed());
                    mats.setUnitPrice(incomingMaterial.getUnitPrice());





                        Materials usedMaterial = materialRepository.findByMaterialName(incomingMaterial.getId(), currentUser.getId());




                        mats.setMaterials(usedMaterial);
                        mats.setUnitPrice(usedMaterial.getUnitPrice());

                    // This link belongs to the variant, not the main product.
                    mats.setProduct(null);
                    mats.setProductMultiple(prod);
                    mats.setUser(currentUser);

                    prod.getMaterials().add(mats);
                }
            }

            multiples.add(
                    prod
            );


        }

        cleanProduct.setProductMultiples(multiples);




        productRepository.save(cleanProduct);

        databaseChecks.calculateProductsStock(user.getId(),false);


        return ResponseEntity.ok(
                new ErrorResponse(
                        "Saved product with multiple product variants",
                        Warnings.OK
                )
        );
    }


    @GetMapping("/removeMultivariantProduct/{id}")
    @Transactional
    public ResponseEntity<ErrorResponse> removeMultiVariantProduct(@PathVariable Long id){

        CustomUserDetails user = common.getUserData();

        Product multiVariantProduct = productRepository.findById(id).orElseThrow();

        if(!multiVariantProduct.getMultipleItems()){
            return ResponseEntity.ok(new ErrorResponse("There was an error completing this action", Warnings.ERROR));
        }

        productRepository.delete(multiVariantProduct);

        return ResponseEntity.ok(new ErrorResponse("Saved product with multiple product variants", Warnings.OK));
    }



    @PostMapping("/saveEditedMultipleProduct")
    @Transactional
    public ResponseEntity<ErrorResponse> saveEdited(@RequestBody Product product) {

        CustomUserDetails user = common.getUserData();
        User currentUser = userRepository.findById(user.getId())
                .orElseThrow();

        Product cleanProduct = productRepository.findById(product.getId())
                .orElseThrow(() -> new RuntimeException(
                        "Product not found: " + product.getId()));

        // Update main product fields.
        cleanProduct.setProductName(product.getProductName());
        cleanProduct.setSku(product.getSku());
        cleanProduct.setDescription(product.getDescription());
        cleanProduct.setPrice(product.getPrice());
        cleanProduct.setDiscount(0L);
        cleanProduct.setMaterialCost(0);
        cleanProduct.setStockQuantity(0L);
        cleanProduct.setLowStockThreshold(0L);
        cleanProduct.setCategory(product.getCategory());
        cleanProduct.setStatus(Status.Enabled);
        cleanProduct.setVisibility(Visibility.Visible);
        cleanProduct.setStockCalculatedManually(false);
        cleanProduct.setUser(currentUser);
        cleanProduct.setProductName(product.getProductName());

        cleanProduct.setMultipleItems(true);


        cleanProduct.getImages().clear();






        // Replace main-product tags, without replacing the collection itself.
        if (product.getTags() != null) {
            cleanProduct.getTags().clear();

            for (var incomingTag : product.getTags()) {
                incomingTag.setId(null);
                incomingTag.setProduct(cleanProduct);
                incomingTag.setUser(currentUser);

                cleanProduct.getTags().add(incomingTag);
            }
        }

        // Replace main-product specifications.
        if (product.getExtraDetails() != null) {
            cleanProduct.getExtraDetails().clear();

            for (var incomingDetail : product.getExtraDetails()) {
                incomingDetail.setId(null);
                incomingDetail.setProduct(cleanProduct);
                incomingDetail.setProductMultiple(null);
                incomingDetail.setUser(currentUser);

                cleanProduct.getExtraDetails().add(incomingDetail);
            }
        }

        // Replace main-product finishing steps.
        if (product.getSteps() != null) {
            cleanProduct.getSteps().clear();

            for (var incomingStep : product.getSteps()) {



                if(incomingStep.getId() != null){

                    ProductFinishSteps productFinishSteps = productFinishStepsRepository.findById(incomingStep.getId()).orElseThrow();
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    cleanProduct.getSteps().add(productFinishSteps);


                }
                else{

                    ProductFinishSteps productFinishSteps = new ProductFinishSteps();
                    productFinishSteps.setProduct(cleanProduct);
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setUuId(UUID.randomUUID().toString());
                    cleanProduct.getSteps().add(productFinishSteps);

                }




            }
        }




        // Rebuild variants using the existing managed collection.
        if (product.getProductMultiples() != null) {


            ProductMultiple variant;


            for (var incomingVariant : product.getProductMultiples()) {

                if(incomingVariant.getId() != null){
                    variant = multipleProductRepository.findById(incomingVariant.getId()).orElseThrow();
                }
                else{
                    variant = new ProductMultiple();
                    variant.setUuid(UUID.randomUUID().toString());
                }

                variant.setProduct(cleanProduct);
                variant.setUser(currentUser);

                variant.setProductName(incomingVariant.getProductName());
                variant.setSku(incomingVariant.getSku());
                variant.setDescription(incomingVariant.getDescription());
                variant.setPrice(incomingVariant.getPrice());
                variant.setDiscount(incomingVariant.getDiscount());
                variant.setMaterialCost(incomingVariant.getMaterialCost());
                variant.setStockQuantity(incomingVariant.getStockQuantity());
                variant.setLowStockThreshold(
                        incomingVariant.getLowStockThreshold());
                variant.setCategory(incomingVariant.getCategory());
                variant.setStatus(incomingVariant.getStatus());
                variant.setVisibility(incomingVariant.getVisibility());
                variant.setStock(incomingVariant.getStock());
                variant.setStockCalculatedManually(incomingVariant.isStockCalculatedManually());

                if(incomingVariant.getColor() == null){
                    variant.setColor("white");
                }
                else{
                    variant.setColor(incomingVariant.getColor());
                }

                // Always replace variant images
                variant.getImages().clear();

                if (incomingVariant.getImages() != null) {
                    for (var incomingImage : incomingVariant.getImages()) {

                        ProductImageData image =
                                copyImageForSave(incomingImage, currentUser);

                        image.setId(null);
                        image.setProduct(cleanProduct);
                        image.setProductMultiple(variant);
                        image.setUser(currentUser);

                        variant.getImages().add(image);
                    }
                }

                // Variant material links.
                if (incomingVariant.getMaterials() != null) {

                    // Remove all existing material links.
                    variant.getMaterials().clear();

                    // Rebuild the collection from the incoming data.
                    for (var incomingMaterial : incomingVariant.getMaterials()) {



                        ProductMaterials materialLink = new ProductMaterials();

                        materialLink.setNameForRefrence(
                                incomingMaterial.getNameForRefrence());

                        materialLink.setNewMaterial(
                                incomingMaterial.isNewMaterial());

                        materialLink.setAmountUsed(
                                incomingMaterial.getAmountUsed());

                        Long  id = incomingMaterial.getMaterials().getId();

//                        try {

//                        } catch (Exception e) {
//
//                            ProductMaterials productMaterials = productMaterialRepository.findById(incomingMaterial.getId()).orElseThrow();
//
//                            id = productMaterials.getMaterials().getId();
//
//                            System.out.println("Found with exseption");
//                        }


                        System.out.println("Id - " + id);


                        Materials usedMaterial = materialRepository
                                .findByMaterialName(
                                        id,
                                        user.getId());



                        materialLink.setMaterials(usedMaterial);
                        materialLink.setUnitPrice(usedMaterial.getUnitPrice());

                        materialLink.setProduct(null);
                        materialLink.setProductMultiple(variant);
                        materialLink.setUser(currentUser);

                        variant.getMaterials().add(materialLink);
                    }

                }


                // Add the variant to the original managed collection.
                cleanProduct.getProductMultiples().add(variant);
            }
        }




        productRepository.save(cleanProduct);
        databaseChecks.calculateProductsStock(user.getId(),false);


        // check if product it self needs to be set to Active or disabled
        if(product.getMultipleItems()){
            logic.checkIfMultiVariantProductsNeedsToBeSetInactiveActive(cleanProduct.getId());
        }


        return ResponseEntity.ok(
                new ErrorResponse(
                        "Saved product with multiple product variants",
                        Warnings.OK
                )
        );
    }

    private ProductImageData copyImageForSave(
            ProductImageData source,
            User currentUser) {

        ProductImageData image = new ProductImageData();

        image.setUuId(source.getUuId());
        image.setImageName(source.getImageName());
        image.setImageType(source.getImageType());
        image.setImageLogic(source.getImageLogic());
        image.setUser(currentUser);

        if (source.getImageData() != null) {
            try {
                image.setImageUrl(
                        convertImages.saveImage(
                                source.getImageData(),
                                source.getImageUrl()
                        )
                );
            } catch (IOException e) {
                throw new RuntimeException(
                        "Failed to save product image", e);
            }
        } else {
            image.setImageUrl(source.getImageUrl());
        }

        image.setImageData(null);

        return image;
    }




    @PostMapping("/getProducts")
    public List<ProductFeedModel> getProducts(@RequestBody ProductFilterHolder productFilterHolder) {

        CustomUserDetails user = common.getUserData();

        productFilterHolder = providedDataChecker.defaultValueChecker(productFilterHolder, ProductFilterHolder.class);




        return productRepository.getAllProducts(
                productFilterHolder.getCategory(),
                productFilterHolder.getStockChoice(),
                productFilterHolder.getVisibility(),
                productFilterHolder.getPrompt(),
                logic.dateConverter(productFilterHolder.getCreatedFrom()),
                logic.dateConverter(productFilterHolder.getCreatedTo()),
                productFilterHolder.getPrice(),
                productFilterHolder.getDiscount(),
                productFilterHolder.getMaterialId(),
                user.getId(),
                PageRequest.of(productFilterHolder.getPage(), productFilterHolder.getPageCount())
        );
    }




    // get product count how many paganation buttons are needed
    @PostMapping("/getPages")
    public Long getProductPages(@RequestBody ProductFilterHolder productFilterHolder) {
        CustomUserDetails user = common.getUserData();

        productFilterHolder = providedDataChecker.defaultValueChecker(productFilterHolder, ProductFilterHolder.class);


        return productRepository.getProductPages(
                productFilterHolder.getCategory(),
                productFilterHolder.getStockChoice(),
                productFilterHolder.getVisibility(),
                productFilterHolder.getPrompt(),
                logic.dateConverter(productFilterHolder.getCreatedFrom()),
                logic.dateConverter(productFilterHolder.getCreatedTo()),
                productFilterHolder.getPrice(),
                productFilterHolder.getDiscount(),
                productFilterHolder.getMaterialId(),
                user.getId(),
                productFilterHolder.getPageCount()
        );
    }



    // load specific product to edit
    @GetMapping("/getProductToId/{id}")
    public ResponseEntity<Product> getItem(@PathVariable Long id){
        Product product = productRepository.findById(id).orElse(null);

        if(product!=null){

            for(var s : product.getMaterials()){
                System.out.println(s.getAmountUsed());
            }


            return ResponseEntity.ok(product);
        }

        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(null);
    }


    @PostMapping("/editProduct")
    public ResponseEntity<ErrorResponse> editProduct(@RequestBody Product product){


        CustomUserDetails user = common.getUserData();

        Product existingProduct = productRepository.findById(product.getId()).orElseThrow();

        User currentUser = userRepository.findById(user.getId()).orElseThrow();

        existingProduct.setProductName(product.getProductName());
        existingProduct.setSku(product.getSku());
        existingProduct.setDescription(product.getDescription());
        existingProduct.setPrice(product.getPrice());
        existingProduct.setDiscount(product.getDiscount());
        existingProduct.setMaterialCost(product.getMaterialCost());
        existingProduct.setStockQuantity(product.getStockQuantity());
        existingProduct.setLowStockThreshold(product.getLowStockThreshold());
        existingProduct.setCategory(product.getCategory());
        existingProduct.setStatus(product.getStatus());
        existingProduct.setVisibility(product.getVisibility());
        existingProduct.setUser(product.getUser());
        existingProduct.setCreated(product.getCreated());
        existingProduct.setUser(currentUser);
        existingProduct.setStockCalculatedManually(product.isStockCalculatedManually());

        if(product.getColor() == null){
            existingProduct.setColor("white");
        }
        else{
            existingProduct.setColor(product.getColor());
        }


        // stock check later
        existingProduct.setStock(Stock.No_Stock);

        if (product.getTags() != null) {
            existingProduct.getTags().clear();
            for (var tag : product.getTags()) {
                tag.setProduct(existingProduct);
                tag.setUser(currentUser);
                existingProduct.getTags().add(tag);
            }
        }


        if (product.getImages() != null) {
            existingProduct.getImages().clear();
            for (var img : product.getImages()) {
                img.setProduct(existingProduct);
                img.setUser(null);
                try {
                    if(img.getImageData() == null) {
                        img.setImageUrl(img.getImageUrl());
                    }
                    else {
                        img.setImageUrl(convertImages.saveImage(img.getImageData(), img.getImageUrl()));
                        img.setImageData(null);
                    }
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                existingProduct.getImages().add(img);
            }
        }

//        if (product.getImages() != null) {
//            existingProduct.getImages().clear();
//            for (var img : product.getImages()) {
//                img.setProduct(existingProduct);
//                img.setUser(currentUser);
//                existingProduct.getImages().add(img);
//            }
//        }

        if (product.getMaterials() != null) {

            existingProduct.getMaterials().clear();
            for (var mat : product.getMaterials()) {

                if(mat.getAmountUsed() <= 0){
                    throw new ValidationException("Taken material amount cannot be 0 " , Warnings.ERROR );
                }

                Materials usedMaterial = materialRepository.findByMaterialName(mat.getId(), user.getId());

                ProductMaterials newProductMaterial = new ProductMaterials();

                newProductMaterial.setNameForRefrence(mat.getNameForRefrence());
                newProductMaterial.setNewMaterial(mat.isNewMaterial());
                newProductMaterial.setAmountUsed(mat.getAmountUsed());
                newProductMaterial.setUnitPrice(usedMaterial.getUnitPrice());
                newProductMaterial.setMaterials(usedMaterial);
                newProductMaterial.setProduct(existingProduct);
                newProductMaterial.setUser(currentUser);

                existingProduct.getMaterials().add(newProductMaterial);
            }
        }

        if (product.getExtraDetails() != null) {
            existingProduct.getExtraDetails().clear();
            for (var detail : product.getExtraDetails()) {
                detail.setProduct(existingProduct);
                detail.setUser(currentUser);
                existingProduct.getExtraDetails().add(detail);
            }
        }

        if (product.getComments() != null) {
            existingProduct.getComments().clear();
            for (var comment : product.getComments()) {
                comment.setProduct(existingProduct);
                existingProduct.getComments().add(comment);
            }
        }

        if (product.getSteps() != null) {
            existingProduct.getSteps().clear();

            for (var incomingStep : product.getSteps()) {


                System.out.println("ba");
                System.out.println(incomingStep.getId());

                if(incomingStep.getId() != null){

                    ProductFinishSteps productFinishSteps = productFinishStepsRepository.findById(incomingStep.getId()).orElseThrow();
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    existingProduct.getSteps().add(productFinishSteps);


                }
                else{

                    ProductFinishSteps productFinishSteps = new ProductFinishSteps();
                    productFinishSteps.setProduct(existingProduct);
                    productFinishSteps.setStepDescription(incomingStep.getStepDescription());
                    productFinishSteps.setStepName(incomingStep.getStepName());
                    productFinishSteps.setUuId(UUID.randomUUID().toString());
                    existingProduct.getSteps().add(productFinishSteps);

                }




            }
        }




        productRepository.save(existingProduct);

        databaseChecks.calculateProductsStock(user.getId(),false);

        actionMaker.makeAction(String.format("product %s was modified successfully",product.getProductName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Product_Updated);

        return ResponseEntity.ok(new ErrorResponse(String.format("product %s was modified successfully",product.getProductName()),Warnings.OK));

    }

    @PostMapping("/removeProduct")
    public ResponseEntity<ErrorResponse> removeProduct(@RequestBody Long id){

        CustomUserDetails user = common.getUserData();

        Product product = productRepository.findById(id).orElseThrow();

        try {
            productRepository.deleteById(id);
        } catch (Exception e) {
                product.setVisibility(Visibility.NonVisible);
                product.setStatus(Status.Disabled);
                productRepository.save(product);


            actionMaker.makeAction(String.format("product %s was placed to the blacklist successfully",product.getProductName()),user.getId(),null,ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.Product_Status_Change);

            return  ResponseEntity.ok(new ErrorResponse(String.format("Product %s is used it is put into a blackList you cannot use it but you can change that",product.getProductName()),Warnings.OK));
        }



        actionMaker.makeAction(String.format("product %s was removed successfully",product.getProductName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Product_Deleted);

        return ResponseEntity.ok(new ErrorResponse("Removed successfully",Warnings.OK));
    }


    @GetMapping("/getProductsForAddOrder")
    public ResponseEntity<List<OrderAddProducts>> getAllProductsForAddNewOrder(){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getAllProductDataForAddNewOrder(user.getId()));

    }

    @GetMapping("/getAllProductsAccordingToTheUser/{prompt}")
    public ResponseEntity<List<Product>> getAllProductsAccordingToTheUser(@PathVariable String prompt){

        CustomUserDetails user = common.getUserData();


        if(prompt.equals("All")){
            prompt = null;
        }

        if(user == null || user.getRole() != Role.ADMIN){
            return ResponseEntity.ok(productRepository.getProductsBriefDataNotSoBriefClientSide(prompt,PageRequest.of(0,10)));
        }

        return ResponseEntity.ok(productRepository.getProductsBriefDataNotSoBrief(user.getId(),prompt,PageRequest.of(0,10)));

    }

    @GetMapping("/getAllCustomProductsAccordingToTheUser")
    public ResponseEntity<List<CustomProduct>> getAllCustomProductsAccordingToTheUser(){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getCustomProductsAccordingToUserId(user.getId()));

    }


    @GetMapping("/getExistingData/{id}")
    public ResponseEntity<List<OrderAddProducts>> getAllCurrentProducts(@PathVariable Long id){

        CustomUserDetails user = common.getUserData();

        System.out.println(id);

        System.out.println("getting data ");
        List<OrderAddProducts> list = productRepository.getExistingDataForOrder(id,user.getId());

        for(var s : list){
            System.out.println(s.getId());
        }

        return ResponseEntity.ok(productRepository.getExistingDataForOrder(id, user.getId()));

    }

    @GetMapping("/getProductMiniStats/{from}/{to}")
    public ResponseEntity<MiniStatHolder> getProductMiniStats(@PathVariable LocalDate from, @PathVariable LocalDate to){
        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getProductMiniStats(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }

    // report page calls

    @GetMapping("/getMiniStats/{fromDate}/{toDate}")
    public ResponseEntity<ReportMiniStatHolder> getMiniStats(
            @PathVariable LocalDate fromDate,
            @PathVariable LocalDate toDate) {

        CustomUserDetails user = common.getUserData();

        LocalDate preFrom = fromDate.withDayOfMonth(1).minusMonths(1);
        LocalDate preTo = preFrom.plusMonths(1).minusDays(1);



        Object[] data = productRepository.getProductReportMiniStats(
                logic.dateConverter(fromDate),
                logic.dateConverter(toDate),
                logic.dateConverter(preFrom),
                logic.dateConverter(preTo),
                user.getId()
        ).get(0);


        ReportMiniStatHolder holder = new ReportMiniStatHolder(
                data[0],
                data[1],
                data[2],
                data[3],
                data[4],
                data[5],
                data[6],
                data[7]
        );

        return ResponseEntity.ok(holder);
    }

    @GetMapping("/getTopProducts/{from}/{to}/{amountOfData}")
    public ResponseEntity<List<GraphDataLongValue>> getTopProducts(@PathVariable LocalDate from, @PathVariable LocalDate to, @PathVariable int amountOfData){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getTopSellingProducts(logic.dateConverter(from),logic.dateConverter(to),PageRequest.of(0,amountOfData),user.getId()));
    }

    @GetMapping("/getPieChartProductReport/{from}/{to}")
    public ResponseEntity<List<ProductReportPieChart>> getPieChartProductReport(@PathVariable LocalDate from, @PathVariable LocalDate to){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getProductByCategory(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }

    @GetMapping("/getLowStockAlerts/{from}/{to}")
    public ResponseEntity<List<ProductLowStockList>> getLowStockAlerts(@PathVariable LocalDate from, @PathVariable LocalDate to){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getProductLowList(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }

    @GetMapping("/getProductPerformance/{from}/{to}")
    public ResponseEntity<List<ProductPerformanceReport>> getProductPerformanceReport(@PathVariable LocalDate from, @PathVariable LocalDate to){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(productRepository.getProductPerformance(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }

    // ====================================================================
    // Client side category
    // ====================================================================

    @GetMapping("/getClientProductCategorys/{amount}")
    public ResponseEntity<List<CategoryDisplay>> getProductPerformanceReport(
            @PathVariable int amount) {

        List<CategoryDisplay> categories = productRepository
                .getCategoryList(PageRequest.of(0, amount))
                .stream()
                .map(row -> new CategoryDisplay(
                        Category.valueOf((String) row[0]),
                        (long) row[1],
                        (String) row[2]
                ))
                .toList();

        return ResponseEntity.ok(categories);
    }


//    @GetMapping("/getProductsClients/{amount}")
//    public List<ProductsClients> getProductsClients(@PathVariable int amount) {
//
//        List<Object[]> results = productRepository.findProductsClients();
//
//        return results.stream()
//                .map(row -> new ProductsClients(
//                        ((Number) row[0]).longValue(),
//                        (String) row[1],
//                        row[2] != null
//                                ? Category.valueOf(row[2].toString())
//                                : null,
//                        Boolean.TRUE.equals(row[3]),
//                        null,
//                        (String) row[4],
//                        row[5],
//                        row[6],
//                        row[7],
//                        row[8],
//                        row[9] != null
//                                ? ((Number) row[9]).doubleValue()
//                                : null,
//                        row[10] != null
//                                ? ((Number) row[10]).longValue()
//                                : null,
//                        (String) row[11]
//                ))
//                .toList();
//    }

    @GetMapping("/getSimilarItems/{category}/{ignore}")
    public List<ProductsClients> getSimilarItems(
            @PathVariable Category category,
            @PathVariable Long ignore) {

        List<Object[]> results = productRepository.findProductsClientsWithCategory(
                category.toString(),
                ignore,
                PageRequest.of(0, 10)
        );

        return results.stream()
                .map(row -> new ProductsClients(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[2] != null
                                ? Category.valueOf(row[2].toString())
                                : null,
                        Boolean.TRUE.equals(row[3]),
                        row[4],
                        (String) row[5],
                        row[6],
                        row[7],
                        row[8],
                        row[9],
                        row[10] != null
                                ? ((Number) row[10]).doubleValue()
                                : null,
                        row[11] != null
                                ? ((Number) row[11]).longValue()
                                : null,
                        (String) row[12],
                        row[13] != null
                                ? ((Number) row[13]).doubleValue()
                                : 0.0,
                        row[14] != null
                                ? ((Number) row[14]).longValue()
                                : 0L,
                        row[15] != null && ((Number) row[15]).intValue() == 1,
                        (String) row[16],
                        (String) row[17]
                ))
                .toList();
    }

    @GetMapping("/getClientCategorysWithCount")
    public List<ClientCategorys> getClientCategorysWithCount() {

        // all items categorys an their count
        List<ClientCategorys> clientCategorys = productRepository.findClientCategorysAndTheirCount();


        // add a last object called All
        Long total = clientCategorys.stream().mapToLong(e-> e.getCount()).sum();

        clientCategorys.add(new ClientCategorys(Category.All, total));

        return clientCategorys;
    }

    @GetMapping("/findAllAvailableMaterialNames")
    public List<String> findAllAvailableMaterialNames() {

        // get all distinct names of the materials
        List<String> materials = productRepository.findAllAvailableMaterialNames();


        return materials;
    }


    @GetMapping("/findAllAvailableColors")
    public List<String> findAllAvailableColors() {

        // get all distinct names of the materials
        List<String> colorsNormal = new ArrayList<>();
        colorsNormal.addAll(productRepository.findColorNormalProducts());
        colorsNormal.addAll(productRepository.findColorMultiProducts());

        colorsNormal = colorsNormal.stream()
                .distinct()
                .toList();



        return colorsNormal;
    }


    @GetMapping("/getProductPriceTrackerInfo/{type}/{prodId}/{multiId}")
    public List<GraphDataStringValue> getProductPrice(
            @PathVariable PriceGraphType type,
            @PathVariable Long prodId,
            @PathVariable Long multiId) {

        Long resolvedMultiId = (multiId == null || multiId == -99L) ? null : multiId;

        List<Object[]> results = switch (type) {
            case CURRENT_YEAR_RECORDED_PRICES ->
                    productRepository.getCurrentYearRecordedPrices(prodId, resolvedMultiId);

            case CURRENT_YEAR_DAILY_PRICES ->
                    productRepository.getCurrentYearDailyPrices(prodId, resolvedMultiId);

            case ALL_YEARS_MIN_AVG_MAX ->
                    productRepository.getAllYearsMinAvgMax(prodId, resolvedMultiId);
        };

        return results.stream()
                .map(r -> new GraphDataStringValue(
                        String.valueOf(r[0]),
                        ((Number) r[1]).doubleValue()
                ))
                .toList();
    }



    @PostMapping("/getProductsAccordingToFilter")
    public List<ProductsClients> getProductsAccordingToFilter(@RequestBody ClientProductsFilter filter) {




        System.out.println(filter.getCategories());
        filter = providedDataChecker.defaultValueChecker(filter, ClientProductsFilter.class);





        List<Object[]> results = productRepository.queryProductsClientsWithFilters(
                filter.getPrompt(),
                filter.getCategories(),
                filter.getPriceFrom(),
                filter.getPriceTo(),
                filter.getMaterials(),
                filter.getColor(),
                filter.getStocks(),
                filter.getDiscount(),
                filter.getStars() == null ? null : Long.valueOf(filter.getStars()),
                PageRequest.of(filter.getPage(), filter.getPageCount())
        );


        List<ProductsClients> items = results.stream()
                .map(row -> new ProductsClients(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[2] != null
                                ? Category.valueOf(row[2].toString())
                                : null,
                        Boolean.TRUE.equals(row[3]),
                        row[4],
                        (String) row[5],
                        row[6],
                        row[7],
                        row[8],
                        row[9],
                        row[10] != null
                                ? ((Number) row[10]).doubleValue()
                                : null,
                        row[11] != null
                                ? ((Number) row[11]).longValue()
                                : null,
                        (String) row[12],
                        row[13] != null
                                ? ((Number) row[13]).doubleValue()
                                : 0.0,
                        row[14] != null
                                ? ((Number) row[14]).longValue()
                                : 0L,
                        row[15] != null && ((Number) row[15]).intValue() == 1,
                        (String) row[16],
                        (String) row[17]
                ))
                .toList();

        switch (filter.getFilterItemsRules()) {

            case MOST_POPULAR -> items = items.stream()
                    .sorted(Comparator.comparing(
                            ProductsClients::getStars,
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ))
                    .toList();

            case LEAST_POPULAR -> items = items.stream()
                    .sorted(Comparator.comparing(
                            ProductsClients::getStars,
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ))
                    .toList();

            case NAME_A_Z -> items = items.stream()
                    .sorted(Comparator.comparing(
                            ProductsClients::getProductName,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)
                    ))
                    .toList();

            case NAME_Z_A -> items = items.stream()
                    .sorted(Comparator.comparing(
                            ProductsClients::getProductName,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER.reversed())
                    ))
                    .toList();

            case PRICE_HIGH_LOW -> items = items.stream()
                    .sorted(Comparator.comparing(
                            p -> getProductSortPrice(p, true),
                            Comparator.nullsLast(Comparator.reverseOrder())
                    ))
                    .toList();

            case PRICE_LOW_HIGH -> items = items.stream()
                    .sorted(Comparator.comparing(
                            p -> getProductSortPrice(p, false),
                            Comparator.nullsLast(Comparator.naturalOrder())
                    ))
                    .toList();
        }


        return items;
    }


    private Double getProductSortPrice(ProductsClients product, boolean highest) {

        if (product.isMultiVariants() && product.getMultiVariantPrices() != null) {

            Object prices = product.getMultiVariantPrices();

            List<Double> values = new ArrayList<>();

            if (prices instanceof Collection<?> collection) {
                values = collection.stream()
                        .filter(Objects::nonNull)
                        .map(p -> ((Number) p).doubleValue())
                        .toList();

            } else if (prices instanceof String str) {
                values = Arrays.stream(str.split(","))
                        .map(String::trim)
                        .map(Double::parseDouble)
                        .toList();
            }

            if (!values.isEmpty()) {
                return highest
                        ? Collections.max(values)
                        : Collections.min(values);
            }
        }

        return product.getNormalProductPrice();
    }

    @PostMapping("/getProductsAccordingToFilterRandom")
    public List<ProductsClients> getProductsAccordingToFilterRandom(@RequestBody ClientProductsFilter filter) {


        System.out.println(filter.getCategories());
        filter = providedDataChecker.defaultValueChecker(filter, ClientProductsFilter.class);





        List<Object[]> results = productRepository.queryProductsClientsWithFiltersRandom(
                filter.getPrompt(),
                filter.getCategories(),
                filter.getPriceFrom(),
                filter.getPriceTo(),
                filter.getMaterials(),
                filter.getColor(),
                filter.getStocks(),
                filter.getDiscount(),
                filter.getStars() == null ? null : Long.valueOf(filter.getStars()),
                PageRequest.of(filter.getPage(), filter.getPageCount())
        );

        return results.stream()
                .map(row -> new ProductsClients(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[2] != null
                                ? Category.valueOf(row[2].toString())
                                : null,
                        Boolean.TRUE.equals(row[3]),
                        row[4],
                        (String) row[5],
                        row[6],
                        row[7],
                        row[8],
                        row[9],
                        row[10] != null
                                ? ((Number) row[10]).doubleValue()
                                : null,
                        row[11] != null
                                ? ((Number) row[11]).longValue()
                                : null,
                        (String) row[12],
                        row[13] != null
                                ? ((Number) row[13]).doubleValue()
                                : 0.0,
                        row[14] != null
                                ? ((Number) row[14]).longValue()
                                : 0L,
                        row[15] != null && ((Number) row[15]).intValue() == 1,
                        (String) row[16],
                        (String) row[17]
                ))
                .toList();
    }


    @PostMapping("/getWhiteListedProducts")
    public List<ProductsClients> getWhiteListedProducts(@RequestBody ClientProductsFilter filter) {

        CustomUserDetails user = common.getUserData();
        filter = providedDataChecker.defaultValueChecker(filter, ClientProductsFilter.class);


        List<Object[]> results = productRepository.getWhiteListedProducts(
                filter.getPrompt(),
                filter.getCategories(),
                filter.getPriceFrom(),
                filter.getPriceTo(),
                filter.getMaterials(),
                filter.getColor(),
                filter.getStocks(),
                filter.getDiscount(),
                filter.getStars() == null ? null : Long.valueOf(filter.getStars()),
                user.getId(),
                PageRequest.of(filter.getPage(), filter.getPageCount())
        );

        return results.stream()
                .map(row -> new ProductsClients(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[2] != null
                                ? Category.valueOf(row[2].toString())
                                : null,
                        Boolean.TRUE.equals(row[3]),
                        row[4],
                        (String) row[5],
                        row[6],
                        row[7],
                        row[8],
                        row[9],
                        row[10] != null
                                ? ((Number) row[10]).doubleValue()
                                : null,
                        row[11] != null
                                ? ((Number) row[11]).longValue()
                                : null,
                        (String) row[12],
                        row[13] != null
                                ? ((Number) row[13]).doubleValue()
                                : 0.0,
                        row[14] != null
                                ? ((Number) row[14]).longValue()
                                : 0L,
                        row[15] != null && ((Number) row[15]).intValue() == 1,
                        (String) row[16],
                        (String) row[17]
                ))
                .toList();
    }



    @PostMapping("/addNewReview")
    public ResponseEntity<ErrorResponse> addNewReview(@RequestBody AddNewReviewProduct comment) {

        CustomUserDetails user = common.getUserData();

        ProductComments comments = new ProductComments();

        if(user == null){
            throw new ValidationException("You need to be logged in to be able to review product",Warnings.ERROR);
        }

        if(comment.getReview() == 0 || comment.getReview() > 5 ){
            throw new ValidationException("Review can only be from 1-5 stars",Warnings.ERROR);
        }

        if(comment.getComment().isBlank()){
            throw new ValidationException("Please leave a comment to continue",Warnings.ERROR);
        }

        System.out.println(comment.getReview());


        Product product = productRepository.findById(comment.getProductId()).orElseThrow();
        User actualUser = userRepository.findById(product.getUser().getId()).orElseThrow();


        comments.setCommenter(user.getUsername());
        comments.setProduct(product);
        comments.setUser(actualUser);

        if(comment.getReview() > 5){
            throw new ValidationException("Something went wrong",Warnings.ERROR);
        }

        comments.setReview(comment.getReview());
        comments.setComment(comment.getComment());

        product.getComments().add(comments);

        productRepository.save(product);


        return ResponseEntity.ok(new ErrorResponse("Saved new review thanks for contributing", Warnings.OK));

    }



    @GetMapping("/getUserFavoriteProducts")
    public List<UserFavoriteProducts> getUserFavoriteProducts() {

        CustomUserDetails user = common.getUserData();

        if(user == null){
            return new ArrayList<UserFavoriteProducts>() ;
        }


        List<UserFavoriteProducts> userFavoriteProducts =userFavoriteProductsRepository.findAllUserFavoriteProducts(user.getId());



        return userFavoriteProducts;
    }

    @GetMapping("/addProductToFavorites/{id}")
    public ResponseEntity<ErrorResponse> addProductToFavorites(@PathVariable Long id) {

        CustomUserDetails user = common.getUserData();

        Product product = productRepository.findById(id).orElseThrow();

        UserFavoriteProducts newFavoriteProduct = new UserFavoriteProducts();
        newFavoriteProduct.setUser(userRepository.findById(user.getId()).orElseThrow());
        newFavoriteProduct.setProduct(id);

        userFavoriteProductsRepository.save(newFavoriteProduct);

      return ResponseEntity.ok(new ErrorResponse(String.format("Whitelisted %s",product.getProductName()), Warnings.OK));
    }

    @GetMapping("/removeProductToFavorites/{id}")
    public ResponseEntity<ErrorResponse> removeProductToFavorites(@PathVariable Long id) {

        CustomUserDetails user = common.getUserData();


        Product product = productRepository.findById(id).orElseThrow();


        userFavoriteProductsRepository.deleteById(userFavoriteProductsRepository.findFavoriteToRemove(user.getId(),product.getId()));

        return ResponseEntity.ok(new ErrorResponse(String.format("Whitelisted %s",product.getProductName()), Warnings.OK));
    }

    @GetMapping("/removeAllHeart")
    public ResponseEntity<ErrorResponse> removeAllHeart() {

        CustomUserDetails user = common.getUserData();

        userFavoriteProductsRepository.deleteAllFavoriteProducts(user.getId());

        return ResponseEntity.ok(new ErrorResponse("All whitelisted products where cleared", Warnings.OK));
    }

    @SneakyThrows
    @PostMapping("/addNewCustomProduct")
    public ResponseEntity<ErrorResponse> addNewCustomProduct(@RequestBody CustomProduct newCustomProduct) {

        CustomUserDetails user = common.getUserData();

        User existingUser = userRepository.findById(user.getId()).orElseThrow();

        CustomProduct customProduct = new CustomProduct();
        customProduct.setUuid(UUID.randomUUID().toString());
        customProduct.setColor(newCustomProduct.getColor());
        customProduct.setMaterialType(newCustomProduct.getMaterialType());
        customProduct.setProductName(newCustomProduct.getProductName());
        customProduct.setProductDescription(newCustomProduct.getProductDescription());
        customProduct.setNotes(newCustomProduct.getNotes());
        customProduct.setWidth(newCustomProduct.getWidth());
        customProduct.setHeight(newCustomProduct.getHeight());
        customProduct.setDepth(newCustomProduct.getDepth());
        customProduct.setPrice(newCustomProduct.getPrice());

        customProduct.setUser(existingUser);

        // Set CustomProduct reference on images
        if (customProduct.getImages() != null) {
            for (ProductImageData image : newCustomProduct.getImages()) {
                image.setCustomProduct(customProduct);
                image.setImageUrl(convertImages.saveImage(image.getImageData(),image.getImageUrl()));
                image.setImageData(null);
                image.setUser(existingUser);
            }
        }

        // Set CustomProduct reference on materials
        if (customProduct.getMaterials() != null) {
            for (var material : newCustomProduct.getMaterials()) {
                material.setCustomProduct(customProduct);
                material.setUser(existingUser);
            }
        }


        // Set CustomProduct reference on finish steps
        if (customProduct.getProductFinishSteps() != null) {
            for (ProductFinishSteps step : newCustomProduct.getProductFinishSteps()) {
                step.setCustomProduct(customProduct);
                step.setUuId(UUID.randomUUID().toString());

            }
        }

        customProduct.setImages(newCustomProduct.getImages());
        customProduct.setMaterials(newCustomProduct.getMaterials());
        customProduct.setProductFinishSteps(newCustomProduct.getProductFinishSteps());


        customProductRepository.save(customProduct);

        databaseChecks.calculateProductsStock(user.getId(),false);



        return ResponseEntity.ok(new ErrorResponse("New custom product was created", Warnings.OK));
    }





}
