package com.example.jwt_demo.controller;

import com.example.jwt_demo.Common.*;
import com.example.jwt_demo.DTOS.Common.GraphDataDateValue;
import com.example.jwt_demo.DTOS.Common.GraphDataStringValue;
import com.example.jwt_demo.DTOS.Common.MiniStatHolder;
import com.example.jwt_demo.DTOS.Common.ReportMiniStatHolder;
import com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialStock;
import com.example.jwt_demo.DTOS.DashBoard.DashBoardMaterialUsageInfo;
import com.example.jwt_demo.DTOS.DashBoard.MaterialLowNo;
import com.example.jwt_demo.DTOS.Material.*;
import com.example.jwt_demo.DTOS.Product.ComboBoxMaterial;
import com.example.jwt_demo.DTOS.StockMovement.StockMovementGrid;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Entity.ProductJoin.ProductMaterials;
import com.example.jwt_demo.Entity.StockMovement;
import com.example.jwt_demo.Enums.*;
import com.example.jwt_demo.FilterDTO.Material.MaterialFilterHolder;
import com.example.jwt_demo.FilterDTO.Material.MaterialViewOnProductUsageFilter;
import com.example.jwt_demo.repository.*;
import com.example.jwt_demo.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/material")
public class MaterialController {

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    StockMovementRepository stockMovementRepository;

    @Autowired
    Common common;

    @Autowired
    Logic logic;

    @Autowired
    DatabaseChecks databaseChecks;

    @Autowired
    ProvidedDataChecker providedDataChecker;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    ActionMaker actionMaker;

    @Autowired
    ConvertImages convertImages;



    @GetMapping("/getMaterialNames")
    public ResponseEntity<List<ComboBoxMaterial>> getMaterialNames(){

        CustomUserDetails user = common.getUserData();
        if(user == null){
            return ResponseEntity.ok(materialRepository.getAllMaterialNamesNoId());
        }


        return ResponseEntity.ok(materialRepository.getAllMaterialNames(user.getId()));


    }

    @GetMapping("/getMaterialAccordingToId/{id}")
    public ResponseEntity<Materials> getMaterialAccordingToId(@PathVariable Long id){


        return ResponseEntity.ok(materialRepository.findById(id).orElseThrow());


    }

    // for quick price analization on textfield
    @PostMapping("/getEstimatedPriceOfMaterialUsed")
    public ResponseEntity<Double> getEstimatedMaterialCost(@RequestBody List<ProductMaterials> productMaterials){

        CustomUserDetails user = common.getUserData();
        if(user == null){
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        double estimatedPrice = 0.0;

        if(productMaterials != null && !productMaterials.isEmpty()) {
            for (var s : productMaterials) {
                Materials usedMaterial = materialRepository.findByMaterialName(s.getId(), user.getId());
                estimatedPrice += (usedMaterial.getUnitPrice() * s.getAmountUsed());
            }

            return  ResponseEntity.ok(estimatedPrice);
        }
        else{
            return  ResponseEntity.status(HttpStatus.BAD_REQUEST).body(0.0);
        }
    }

    @PostMapping("/getMaterialDataAccordingToName")
    public ResponseEntity<Materials> getMaterialDataToName(@RequestBody Long name){

        CustomUserDetails user = common.getUserData();


        Materials usedMaterial = materialRepository.findByMaterialName(name, user.getId());

        if(usedMaterial !=null){
            return  ResponseEntity.ok(usedMaterial);
        }

        return ResponseEntity.ok(new Materials());

    }


    @PostMapping("/checkIfMaterialsAmountIsInStock")
    public ResponseEntity<String> checkIfMaterialsDontExceedStockLimtis(@RequestBody List<ProductMaterials> productMaterials){

        CustomUserDetails user = common.getUserData();


        List<String> errorMessage = new ArrayList<>();

        if(productMaterials != null && !productMaterials.isEmpty()) {
            for (var s : productMaterials) {

                Materials usedMaterial = materialRepository.findByMaterialName(s.getId(), user.getId());
                if(usedMaterial.getInStock() == 0){
                    errorMessage.add(String.format("%s %s %d %s %d",s.getNameForRefrence(),"will not be able to produce due to  taken material taken:",s.getAmountUsed(),"being too much for existing stock", usedMaterial.getInStock()));
                }
                if (usedMaterial.getInStock() - s.getAmountUsed() <= 2){
                    errorMessage.add(String.format("%s %s %s %d","Product:", s.getNameForRefrence(), "will deplete stock current stock: ", usedMaterial.getInStock()));
                }

            }
        }


        String itemsThatWillCauseProblems = String.join("  |  ",errorMessage);




        return  ResponseEntity.ok(itemsThatWillCauseProblems);
    }


    @PostMapping("/getAllMaterialForFeed")
    public ResponseEntity<List<MaterialBriefDto>> getAllMaterialForFeed(
            @RequestBody MaterialFilterHolder filter
    ) {

        CustomUserDetails user = common.getUserData();

        filter = providedDataChecker.defaultValueChecker(filter, MaterialFilterHolder.class);


        return ResponseEntity.ok(
                materialRepository.getExistingMaterialDataForFeed(filter.getMaterialTypeChoice(),
                        filter.getActiveInactive(),
                        filter.getStockAmountChoice(),
                        filter.getMinThresholdChoice(),
                        filter.getUnitPriceChoice(),
                        logic.dateConverter(filter.getFromDateChoice()),
                        logic.dateConverter(filter.getTodDateChoice()),
                        filter.getStockChoice(),
                        filter.getPromtChoice(),
                        PageRequest.of(filter.getPage(), filter.getPageCount()),
                        user.getId())
        );
    }


    @PostMapping("/getTotalPages")
    public ResponseEntity<Long> getAmountOfPages(
            @RequestBody MaterialFilterHolder filter
    ) {

        CustomUserDetails user = common.getUserData();

        filter = providedDataChecker.defaultValueChecker(filter, MaterialFilterHolder.class);

        Long count = materialRepository.getTotalPages(filter.getMaterialTypeChoice(),
                filter.getActiveInactive(),
                filter.getStockAmountChoice(),
                filter.getMinThresholdChoice(),
                filter.getUnitPriceChoice(),
                logic.dateConverter(filter.getFromDateChoice()),
                logic.dateConverter(filter.getTodDateChoice()),
                filter.getStockChoice(),
                filter.getPromtChoice(),
                user.getId());


        return ResponseEntity.ok(count);
    }



    @GetMapping("/getMaterialMiniStats/{fromDate}/{toDate}")
    public ResponseEntity<MiniStatHolder> getMaterialMiniStats(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){
        CustomUserDetails user = common.getUserData();
        return ResponseEntity.ok(materialRepository.getMaterialMiniStats(logic.dateConverter(fromDate),logic.dateConverter(toDate), user.getId()));
    }


    @PostMapping("/createNewMaterial")
    public ResponseEntity<ErrorResponse> createNewMaterial(@RequestBody Materials mat){

        CustomUserDetails user = common.getUserData();

        // checks if there is any null or is empty values
        providedDataChecker.checkEmptyValue(mat, Materials.class);

        Materials newMat = new Materials();

        newMat.setUnitPrice(mat.getUnitPrice());
        newMat.setMaterialWeight(mat.getMaterialWeight());
        newMat.setDeliveryDate(mat.getDeliveryDate());
        newMat.setDefaultTimePeriod(mat.getDefaultTimePeriod());
        newMat.setUnit(mat.getUnit());
        newMat.setMaterialTextures(mat.getMaterialTextures());
        newMat.setMaterialFinishType(mat.getMaterialFinishType());
        newMat.setMaterialGrainPatterns(mat.getMaterialGrainPatterns());
        newMat.setVendorReference(mat.getVendorReference());

        // ============ Name ============================
        // later check with AI if this is not bad
        newMat.setMaterialName(mat.getMaterialName());

        // ============ in stock value ============================

        newMat.setInStock(mat.getInStock());


        // ============ in min threshold value ============================


        newMat.setMinThresHold(mat.getMinThresHold());

        if (newMat.getInStock() == 0) {
            newMat.setStock(Stock.No_Stock);
        } else if (newMat.getInStock() <= newMat.getMinThresHold()) {
            newMat.setStock(Stock.Low_Stock);
        } else {
            newMat.setStock(Stock.In_Stock);
        }

        // ============ in min setEnabled value ============================
        // default value
        newMat.setEnabled(ActiveInactive.ACTIVE);



        // check later with AI
        newMat.setDescription(mat.getDescription());

        newMat.setMaterialType(mat.getMaterialType());

        User user1 = userRepository.findById(user.getId()).orElseThrow();
        newMat.setUser(user1);

        newMat.setMaterialUrl(mat.getMaterialUrl());

        newMat.setCareInstructions(mat.getCareInstructions());

        newMat.setMaterialColor(mat.getMaterialColor());

        newMat.setReserved(0L);


        if (mat.getImages() != null) {
            for (var img : mat.getImages()) {
                img.setMaterials(newMat);
                try {
                    img.setImageUrl(convertImages.saveImage(img.getImageData(), img.getImageUrl()));
                    img.setImageData(null);
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
                newMat.getImages().add(img);
            }
        }

        newMat.setImages(newMat.getImages());

        materialRepository.save(newMat);

        // SAVE NEW MOVEMENT

        StockMovement stockMovement = new StockMovement();
        stockMovement.setMaterials(newMat);
        stockMovement.setType(Type.IN);
        stockMovement.setBalance(newMat.getInStock());
        stockMovement.setAmountTakeAdd(newMat.getInStock());
        stockMovement.setUser(userRepository.findById(user.getId()).orElseThrow());

        stockMovementRepository.save(stockMovement);



        actionMaker.makeAction(String.format("Material %s was saved successfully",newMat.getMaterialName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Material_Created);

        return ResponseEntity.ok(new ErrorResponse(mat.getMaterialName() + " Material saved successfully", Warnings.OK));
    }





    @PostMapping("/editExistingMaterial")
    public ResponseEntity<ErrorResponse> editMaterial(@RequestBody Materials mat){

        CustomUserDetails user = common.getUserData();

        User actualUser = userRepository.findById(user.getId()).orElseThrow();

        // checks if there is any null or is empty values
        providedDataChecker.checkEmptyValue(mat, Materials.class);

        Materials existingMat = materialRepository.findById(mat.getId()).orElseThrow();
        Long amountWas = existingMat.getInStock();


        existingMat.setUnitPrice(mat.getUnitPrice());
        existingMat.setMaterialWeight(mat.getMaterialWeight());
        existingMat.setDeliveryDate(mat.getDeliveryDate());
        existingMat.setDefaultTimePeriod(mat.getDefaultTimePeriod());
        existingMat.setUnit(mat.getUnit());
        existingMat.setMaterialTextures(mat.getMaterialTextures());
        existingMat.setMaterialFinishType(mat.getMaterialFinishType());
        existingMat.setMaterialGrainPatterns(mat.getMaterialGrainPatterns());
        existingMat.setVendorReference(mat.getVendorReference());



        // ============ Name ============================
        // later check with AI if this is not bad
        existingMat.setMaterialName(mat.getMaterialName());

        // ============ in stock value ============================

        existingMat.setInStock(mat.getInStock());


        // ============ in min threshold value ============================


        existingMat.setMinThresHold(mat.getMinThresHold());

        if (existingMat.getInStock() == 0) {
            existingMat.setStock(Stock.No_Stock);
        } else if (existingMat.getInStock() <= existingMat.getMinThresHold()) {
            existingMat.setStock(Stock.Low_Stock);
        } else {
            existingMat.setStock(Stock.In_Stock);
        }

        // ============ in min setEnabled value ============================
        // default value
        existingMat.setEnabled(mat.getEnabled());



        // check later with AI
        existingMat.setDescription(mat.getDescription());

        existingMat.setMaterialType(mat.getMaterialType());

        //newMat.setUser();

        existingMat.setMaterialUrl(mat.getMaterialUrl());

        existingMat.setCareInstructions(mat.getCareInstructions());

        existingMat.setMaterialColor(mat.getMaterialColor());

        existingMat.setMaterialTextures(mat.getMaterialTextures());
        existingMat.setMaterialTextures(mat.getMaterialTextures());
        existingMat.setMaterialGrainPatterns(mat.getMaterialGrainPatterns());
        existingMat.setUnitPrice(mat.getUnitPrice());
        existingMat.setMaterialWeight(mat.getMaterialWeight());
        existingMat.setMaterialFinishType(mat.getMaterialFinishType());
        existingMat.setUnit(mat.getUnit());
        existingMat.setDeliveryDate(mat.getDeliveryDate());
        existingMat.setDefaultTimePeriod(mat.getDefaultTimePeriod());




        if (mat.getImages() != null) {
            existingMat.getImages().clear();
            for (var img : mat.getImages()) {
                img.setMaterials(existingMat);
                img.setUser(actualUser);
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
                existingMat.getImages().add(img);
            }
        }









        Long amountCurrent = mat.getInStock();









        materialRepository.save(existingMat);

        logic.materialMovementTracker(user.getId(), null, mat.getId(), amountWas,amountCurrent);

        databaseChecks.calculateProductsStock(null,false);

        actionMaker.makeAction(String.format("Material %s was edited successfully",existingMat.getMaterialName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Material_Updated);


        return ResponseEntity.ok(new ErrorResponse(String.format("Material %s was edited successfully",existingMat.getMaterialName()), Warnings.OK));
    }


    @GetMapping("/deleteMaterial/{id}")
    public ResponseEntity<?> deleteMaterial(@PathVariable Long id){

        CustomUserDetails user = common.getUserData();

        Materials material = materialRepository.findById(id).orElseThrow();

        try{

            materialRepository.delete(material);

            actionMaker.makeAction(String.format("Material %s was deleted successfully",material.getMaterialName()),user.getId(),null,ActionTrackerEnum.USER, ActionDesciptionEnum.Material_Deleted);

            return ResponseEntity.ok(new ErrorResponse(String.format("Material %s was deleted successfully",material.getMaterialName()), Warnings.OK));

        }catch (Exception e){


            // get all types of items
            List<Long> products = productRepository.idsOfNormalProductComparedToMaterial(material.getId());

            List<Long> productMultiple =productRepository.idsOfMultiProductComparedToMaterial(material.getId());

            if(products.isEmpty() && productMultiple.isEmpty()) {


                material.setEnabled(ActiveInactive.INACTIVE);

                materialRepository.save(material);

                actionMaker.makeAction(String.format("Material %s was set to Inactive successfully",material.getMaterialName()),user.getId(),null,ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.Material_Status_Change);
                return ResponseEntity.ok(new ErrorResponse(String.format("Material %s was set to Inactive successfully",material.getMaterialName()), Warnings.OK));
            }
            else{
                return ResponseEntity.ok(new MaterialConfirmationToRemove("Material  " + material.getMaterialName(),
                        "Please verify that you are aware that products that contain this material will be effected",
                        id,
                        productRepository.prodsOfNormalProductComparedToMaterial(material.getId()),
                        productRepository.prodsOfMultiProductComparedToMaterial(material.getId())));
            }
        }


    }

    @GetMapping("/confirmDeactivateMaterial/{id}")
    public ResponseEntity<ErrorResponse> confirmDeleteMaterial(@PathVariable Long id){

        CustomUserDetails user = common.getUserData();

        Materials material = materialRepository.findById(id).orElseThrow();


            material.setEnabled(ActiveInactive.INACTIVE);

            materialRepository.save(material);

            actionMaker.makeAction(String.format("Material %s was set to Inactive successfully",material.getMaterialName()),user.getId(),null,ActionTrackerEnum.SYSTEM, ActionDesciptionEnum.Material_Status_Change);

            // get all types of items
            List<Long> products = productRepository.idsOfNormalProductComparedToMaterial(material.getId());

            List<Long> productMultiple =productRepository.idsOfMultiProductComparedToMaterial(material.getId());

            long amount = products.size();
            amount += productMultiple.size();

            for(var s : products){


                Product prod = productRepository.findById(s).orElseThrow();

                System.out.println(prod.getProductName());

                prod.getMaterials().removeIf(
                        m -> Objects.equals(m.getMaterials().getId(), material.getId())
                );

                productRepository.save(prod);
            }

            for(var s : productMultiple){

                ProductMultiple prod = multipleProductRepository.findById(s).orElseThrow();

                System.out.println(prod.getProductName());


                prod.getMaterials().removeIf(
                        m -> Objects.equals(m.getMaterials().getId(), material.getId())
                );

                multipleProductRepository.save(prod);
            }


        databaseChecks.calculateProductsStock(null,false);

// modify the price of the material reuse that in databasechecks or logic


        logic.addNewNotification(logic.extractMainImage(null,material.getImages()),
                "Material was removed from products",
                String.format("%d products were modified ", amount),null,
                NotificationTypes.SYSTEM,
                null,
                null,
                user.getId());

        logic.reCalculateProductsMaterialCost();



        return ResponseEntity.ok(new ErrorResponse(String.format("Material %s was set to Inactive successfully",material.getMaterialName()), Warnings.OK));



    }




    @GetMapping("/getMaterial/{id}")
    public ResponseEntity<Materials> getEditData(@PathVariable Long id){

        Materials material = materialRepository.findById(id).orElseThrow();


        return ResponseEntity.ok(material);
    }


    // report page calls

    @GetMapping("/getMaterialMiniStatData/{fromDate}/{toDate}")
    public ResponseEntity<ReportMiniStatHolder> getMaterialMiniStatData(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){

        CustomUserDetails user = common.getUserData();

        LocalDate preFrom = fromDate.withDayOfMonth(1).minusMonths(1);

        LocalDate preTo = preFrom.plusMonths(1).minusDays(1);


        return ResponseEntity.ok(materialRepository.getProductMiniStats(logic.dateConverter(fromDate),logic.dateConverter(toDate),logic.dateConverter(preFrom),logic.dateConverter(preTo), user.getId()));

    }

    @GetMapping("/getMaterialByStatus/{fromDate}/{toDate}")
    public ResponseEntity<MaterialReportPieChart> getMaterialPieChart(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){

        CustomUserDetails user = common.getUserData();

        System.out.println(fromDate);

        return ResponseEntity.ok(materialRepository.MaterialReportPieChart(logic.dateConverter(fromDate),logic.dateConverter(toDate), user.getId()));

    }

    @GetMapping("/getMaterialByLineChart/{fromDate}/{toDate}")
    public ResponseEntity<List<GraphDataDateValue>> getProductLineChartData(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(materialRepository.productReportLineBar(logic.dateConverter(fromDate),logic.dateConverter(toDate), user.getId()));

    }

    @GetMapping("/getMaterialLowStock/{fromDate}/{toDate}")
    public ResponseEntity<List<MaterialLowStockGrid>> getLowStockMaterials(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(materialRepository.getProductLowFeed(logic.dateConverter(fromDate),logic.dateConverter(toDate),PageRequest.of(0,5), user.getId()));

    }

    @GetMapping("/getMaterialMovement/{fromDate}/{toDate}")
    public ResponseEntity<List<StockMovementGrid>> getMaterialMovement(@PathVariable LocalDate fromDate, @PathVariable LocalDate toDate){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(stockMovementRepository.stockMovementHistory(logic.dateConverter(fromDate),logic.dateConverter(toDate),PageRequest.of(0,20), user.getId()));

    }

    @GetMapping("/getAllAvailableMaterials/{prompt}")
    public ResponseEntity<List<MaterialInfo>> getProductPerformanceReport(@PathVariable String prompt){

        CustomUserDetails user = common.getUserData();

        if(prompt.equals("All")){
            prompt = null;
        }

        return ResponseEntity.ok(materialRepository.getMaterialInfo(user.getId(),prompt));
    }

    @GetMapping("/getMaterialInfoAccordingToId/{id}/{productId}")
    public ResponseEntity<MaterialInfo> getMaterialInfoAccordingToId(@PathVariable Long id,@PathVariable Long productId){

        CustomUserDetails user = common.getUserData();

        MaterialInfo materialInfo;

        if(productId != null){
            materialInfo = materialRepository.getMaterialInfoAccordingToId(id, user.getId(),productId);
        }
        else{
            materialInfo = materialRepository.getMaterialInfoAccordingToIdNoProduct(id, user.getId());
        }


        return ResponseEntity.ok(materialInfo);
    }




    // ======================================================
    // related prodcuts for the material main page quick action product view
    //==========================================================
    @PostMapping("/getRelatedProductsAccordingToMaterial")
    public ResponseEntity<List<RelatedProducts>> getRelatedProductsAccordingToMaterial(
            @RequestBody MaterialViewOnProductUsageFilter filterData) {

        CustomUserDetails user = common.getUserData();

        filterData = providedDataChecker.defaultValueChecker(
                filterData, MaterialViewOnProductUsageFilter.class
        );

        List<RelatedProducts> products = materialRepository
                .getRelatedProductsAccordingToMaterial(
                        filterData.getId(),
                        filterData.getPrompt(),
                        PageRequest.of(filterData.getPage(), filterData.getPageCount())
                )
                .stream()
                .map(row -> new RelatedProducts(
                        ((Number) row[0]).longValue(),
                        (String) row[1],
                        row[2] == null ? null : Category.valueOf((String) row[2]),
                        ((Number) row[3]).longValue(),
                        (String) row[4],
                        row[5] != null && ((Number) row[5]).intValue() != 0,
                        row[6] != null && ((Number) row[6]).intValue() != 0
                ))
                .toList();

        return ResponseEntity.ok(products);
    }

    // ======================================================
    // related prodcuts for the material main page quick action product view
    //==========================================================
    @PostMapping("/getRelatedProductsPages")
    public ResponseEntity<Long> getRelatedProductsPages(@RequestBody MaterialViewOnProductUsageFilter filterData ){
        CustomUserDetails user = common.getUserData();

        filterData = providedDataChecker.defaultValueChecker(filterData, MaterialViewOnProductUsageFilter.class);

        return ResponseEntity.ok(materialRepository.getRelatedProductsPages(filterData.getId(), filterData.getPrompt(), filterData.getPageCount()));
    }



    // dashBoard

    @GetMapping("/getDashBoardMiniStatas/{from}/{to}")
    public ResponseEntity<DashBoardMaterialStock> getDashBoardMiniStatas(@PathVariable LocalDate from, @PathVariable LocalDate to){
        CustomUserDetails user = common.getUserData();
        return ResponseEntity.ok(materialRepository.dashboardMiniStat(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }

    @GetMapping("/getMiniDashboardTwoMoreIndepth/{from}/{to}")
    public ResponseEntity<DashBoardMaterialUsageInfo> getMiniDashboardTwoMoreIndepth(@PathVariable LocalDate from, @PathVariable LocalDate to){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(materialRepository.getCurrentMonthMaterialUsage(logic.dateConverter(from),logic.dateConverter(to), user.getId()));
    }


    @GetMapping("/getMaterialLowNoStock")
    public ResponseEntity<List<MaterialLowNo>> getMaterialLowNoStock(){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(materialRepository.getMaterialLowNoStock(user.getId()));
    }




    @GetMapping("/getMaterialPriceTrackerInfo/{type}/{id}")
    public List<GraphDataStringValue> getMaterialPriceTrackerInfo(
            @PathVariable PriceGraphType type, @PathVariable Long id) {

        List<Object[]> results = switch (type) {

            case CURRENT_YEAR_RECORDED_PRICES ->
                    materialRepository.getCurrentYearRecordedPrices(id);

            case CURRENT_YEAR_DAILY_PRICES ->
                    materialRepository.getCurrentYearDailyPrices(id);

            case ALL_YEARS_MIN_AVG_MAX ->
                    materialRepository.getAllYearsMinAvgMax(id);


        };

        return results.stream()
                .map(r -> new GraphDataStringValue(
                        String.valueOf(r[0]),
                        ((Number) r[1]).doubleValue()
                ))
                .toList();
    }




}
