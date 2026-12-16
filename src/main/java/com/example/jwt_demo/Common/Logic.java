package com.example.jwt_demo.Common;

import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Enums.ImageLogic;
import com.example.jwt_demo.Enums.NotificationTypes;
import com.example.jwt_demo.Enums.Type;
import com.example.jwt_demo.Enums.Visibility;
import com.example.jwt_demo.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class Logic {

    @Autowired
    StockMovementRepository stockMovementRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    UserRepository userRepository;

    @Autowired
    NotificationRepository notificationRepository;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    public LocalDateTime dateConverter(LocalDate givenDate) {

        if (givenDate == null || givenDate.equals(LocalDate.of(1000, 12, 12))) {
            return null;
        }

        return givenDate.atStartOfDay();
    }


    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }



    public void materialMovementTracker(Long userId,Long orderId, Long materialId, Long stockWas, Long stockNew ){

        Orders orders = null;

        if(orderId != null) {
           orders = orderRepository.findById(orderId).orElseThrow();
        }

        System.out.println("Material id " + materialId);

        Materials materials = materialRepository.findById(materialId).orElseThrow();


        StockMovement stockMovement = new StockMovement();
        stockMovement.setMaterials(materials);
        stockMovement.setOrders(orders);
        stockMovement.setUser(userRepository.findById(userId).orElseThrow());


        Long diffrence = Math.abs(stockWas - stockNew);

        System.out.println("DIFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFFF");
        System.out.println(diffrence);
        if(diffrence == 0){
            return;
        }

        if(stockNew > stockWas){

            stockMovement.setType(Type.IN);
            stockMovement.setAmountTakeAdd(Math.abs(stockWas - stockNew));
            stockMovement.setBalance(stockWas + diffrence);

        }
        if(stockNew < stockWas){

            stockMovement.setType(Type.OUT);
            stockMovement.setAmountTakeAdd(Math.abs(stockWas - stockNew));
            stockMovement.setBalance(Math.abs(stockWas - diffrence));
        }

        stockMovementRepository.save(stockMovement);


    }

    public void addNewNotification(String image, String notificationName, String message, String highlightedText, NotificationTypes type, Long itemId, Long sender, Long receiver){


        User senderUser = null;

        if(sender != null) {
            senderUser = userRepository.findById(sender).orElseThrow();
        }

        User receiverUser = null;

        if(receiver != null) {
            receiverUser = userRepository.findById(receiver).orElseThrow();
        }

        Notifications notification = new Notifications();
        notification.setNotificationImage(image);
        notification.setNotificationName(notificationName);
        notification.setMessage(message);
        notification.setMessageHighLightedText(highlightedText);
        notification.setNotificationType(type);
        notification.setItemId(itemId);
        notification.setSender(senderUser);
        notification.setReceiver(receiverUser);

        notification.setReadedNotification(false);

        notificationRepository.save(notification);

    }



    public String extractMainImage(List<ProductImageData> productImage, List<MaterialImageData> materialImage){

        String mainImage = "No_picture.png";

        if(productImage == null){
            for(var s : materialImage){
                if(s.getImageLogic().equals(ImageLogic.Main)){
                    mainImage = s.getImageUrl();
                }
            }
        }
        else{

            for(var s : productImage){
                if(s.getImageLogic().equals(ImageLogic.Main)){
                    mainImage = s.getImageUrl();
                }
            }

        }

        return mainImage;

    }

    public void reCalculateProductsMaterialCost(){

        List<Product> normalProducts = productRepository.findAll();

        List<ProductMultiple> multiProducts = multipleProductRepository.findAll();


        if(!normalProducts.isEmpty()){
            for(var s : normalProducts){

                for(var mats : s.getMaterials()){

                    mats.setUnitPrice(mats.getMaterials().getUnitPrice());

                }

                productRepository.save(s);

            }
        }
        if(!multiProducts.isEmpty()){
            for(var s : multiProducts){


                for(var mats : s.getMaterials()){

                    mats.setUnitPrice(mats.getMaterials().getUnitPrice());

                }

                multipleProductRepository.save(s);

            }
        }




    }


    public void changeProductMaterialCosts(Long materialId){


        List<Long> normalProducts = productRepository.idsOfNormalProductComparedToMaterial(materialId);

        List<Long> multiProducts = productRepository.idsOfMultiProductComparedToMaterial(materialId);

        System.out.println(normalProducts.isEmpty());
        System.out.println(multiProducts.isEmpty());


        if(!normalProducts.isEmpty()){

            // notification stuff
            Product products = new Product();
            Long amount = 0L;
            Long userId = 0L;


            for(var s : normalProducts){
                Product product = productRepository.findById(s).orElseThrow();
                Materials material = materialRepository.findById(materialId).orElseThrow();

                products = product;
                userId = material.getUser().getId();
                amount++;

                Double totalMaterialCost = 0.0;

                for(var mats : product.getMaterials()){

                    if(mats.getMaterials().equals(material)) {
                        mats.setUnitPrice(material.getUnitPrice());
                    }
                }

                for(var mats : product.getMaterials()){
                    totalMaterialCost += mats.getUnitPrice();
                }

                product.setMaterialCost(totalMaterialCost);

                productRepository.save(product);


            }


            addNewNotification(extractMainImage(products.getImages(),null),
                    String.format("Product %s material price have changed",products.getProductName()),
                    "Product material cost has changed for " + amount + " individual products"  ,"Single products",
                    NotificationTypes.PRICE,
                    null,
                    null,
                    userId);
        }

        if(!multiProducts.isEmpty()){

            // notification stuff
            ProductMultiple products = new ProductMultiple();
            Long amount = 0L;
            Long userId = 0L;

            for(var s : multiProducts){
                ProductMultiple product = multipleProductRepository.findById(s).orElseThrow();
                Materials material = materialRepository.findById(materialId).orElseThrow();

                products = product;
                userId = material.getUser().getId();
                amount++;

                Double totalMaterialCost = 0.0;

                for(var mats : product.getMaterials()){
                    if(mats.getMaterials().equals(material)) {
                        mats.setUnitPrice(material.getUnitPrice());
                    }
                }


                for(var mats : product.getMaterials()){
                    totalMaterialCost += mats.getUnitPrice();
                }

                product.setMaterialCost(totalMaterialCost);

                multipleProductRepository.save(product);

            }


            addNewNotification(extractMainImage(products.getImages(),null),
                    String.format("Product %s material price have changed",products.getProductName()),
                    "Product material cost has changed for " + amount + " individual products"  ,"Multi variant products",
                    NotificationTypes.PRICE,
                    null,
                    null,
                    userId);



        }


    }

    public void checkIfMultiVariantProductsNeedsToBeSetInactiveActive(Long id){

        Product product = productRepository.findById(id).orElseThrow();

        if(product.getProductMultiples().isEmpty()){
            return;
        }

        if(product.getMultipleItems()){
            boolean allInactive = true;

            for(var s : product.getProductMultiples()){
                if(s.getVisibility().equals(Visibility.Visible)){
                    allInactive = false;
                }
            }
            if(allInactive){
                product.setVisibility(Visibility.NonVisible);
            }
            else if(product.getVisibility().equals(Visibility.NonVisible)){
                product.setVisibility(Visibility.Visible);
            }

            productRepository.save(product);

        }
        else{
            return;
        }

    }


}
