package com.example.jwt_demo.controller.QuickActions;

import com.example.jwt_demo.Common.DatabaseChecks;
import com.example.jwt_demo.Common.ErrorResponse;
import com.example.jwt_demo.Common.Logic;
import com.example.jwt_demo.Entity.Materials;
import com.example.jwt_demo.Enums.Warnings;
import com.example.jwt_demo.FilterDTO.Order.OrderFilterHolder;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.controller.Common;
import com.example.jwt_demo.repository.MaterialRepository;
import com.example.jwt_demo.repository.OrderRepository;
import com.example.jwt_demo.security.CustomUserDetails;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/quickMaterialActions")
public class MaterialQuickActions {

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    DatabaseChecks databaseChecks;

    @Autowired
    Common common;

    @Autowired
    Logic logic;

    @GetMapping("/updateMaterialStock/{materialId}/{NewStock}")
    public ResponseEntity<ErrorResponse> updateMaterialStock(@PathVariable Long materialId,@PathVariable Long NewStock) {

        CustomUserDetails user = common.getUserData();

        Materials materials = materialRepository.findById(materialId).orElseThrow();

        Long oldMaterialStock = materials.getInStock();

        if(materials.getUser().getId() != user.getId()){
            throw new ValidationException("Something went wrong",Warnings.ERROR);
        }


        Long stock = materials.getInStock();

        Long updatedStock = stock + NewStock;

        if(updatedStock < 0){
            throw new ValidationException("Cannot update material stock is lower than 0",Warnings.ERROR);
        }

        materials.setInStock(updatedStock);

        materialRepository.save(materials);
        databaseChecks.calculateProductsStock(null,false);
        logic.materialMovementTracker(user.getId(),null,materialId,oldMaterialStock,materials.getInStock());
        materialRepository.recalculteStockJustAccordingToLowThreAndStock(user.getId());


        return ResponseEntity.ok(new ErrorResponse("Material updated", Warnings.OK));

    }


    @GetMapping("/updateMaterialDeliveryDate/{materialId}/{newDeliveryDate}")
    public ResponseEntity<ErrorResponse> updateMaterialDeliveryDate(@PathVariable Long materialId,@PathVariable LocalDate newDeliveryDate){

        CustomUserDetails user = common.getUserData();

        Materials materials = materialRepository.findById(materialId).orElseThrow();

        if(materials.getUser().getId() != user.getId()){
            throw new ValidationException("Something went wrong",Warnings.ERROR);
        }

        LocalDate oldDeliveryDate = materials.getDeliveryDate();

        if(oldDeliveryDate.isBefore(LocalDate.now())){
            throw new ValidationException("Date cannot be before today",Warnings.ERROR);
        }

        materials.setDeliveryDate(newDeliveryDate);

        materialRepository.save(materials);


        return ResponseEntity.ok(new ErrorResponse("Material updated", Warnings.OK));
    }

}
