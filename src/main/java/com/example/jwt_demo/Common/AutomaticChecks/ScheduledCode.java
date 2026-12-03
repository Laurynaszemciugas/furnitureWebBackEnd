package com.example.jwt_demo.Common.AutomaticChecks;

import com.example.jwt_demo.Common.InternetScraper.PriceResult;
import com.example.jwt_demo.Common.InternetScraper.Scraper;
import com.example.jwt_demo.Common.Logic;
import com.example.jwt_demo.Common.OrderAcceptance.OrderAcceptingModels;
import com.example.jwt_demo.Entity.*;
import com.example.jwt_demo.Enums.NotificationTypes;
import com.example.jwt_demo.Enums.OrderProcessing;
import com.example.jwt_demo.repository.*;
import jakarta.transaction.Transactional;
import lombok.SneakyThrows;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

@Service
public class ScheduledCode {


    @Autowired
    UserRepository userRepository;

    @Autowired
    OrderRepository orderRepository;

    @Autowired
    MaterialRepository materialRepository;

    @Autowired
    OrderAcceptingModels orderAcceptingModels;

    @Autowired
    ProductRepository productRepository;

    @Autowired
    MultipleProductRepository multipleProductRepository;

    @Autowired
    ProductPriceTrackerRepository productPriceTrackerRepository;

    @Autowired
    Scraper scraper;

    @Autowired
    Logic logic;

    // ===============================================================
    // Product cost tracker
    // ===============================================================

    @Scheduled(cron = "0 */30 * * * MON-FRI")
    @Transactional
    public void productPriceTracker(){

        System.out.println("baaaa");

        List<Product> products = productRepository.findAll();

        if(!products.isEmpty()){

            User user = products.get(0).getUser();
            logic.addNewNotification("No_picture.png",
                    "Product price tracker",
                    "Products prices was saved to the memory",null,
                    NotificationTypes.SYSTEM,
                    null,
                    null,
                    user.getId());

        for(var s : products){



            if(s.getMultipleItems()){
                for(var multi : s.getProductMultiples()){
                    ProductPriceTracker productPriceTracker = new ProductPriceTracker();

                    productPriceTracker.setProduct(s);
                    productPriceTracker.setPrice(multi.getPrice());
                    productPriceTracker.setProductMultiple(multi);

                    productPriceTrackerRepository.save(productPriceTracker);
                }
            }
            else{
                ProductPriceTracker productPriceTracker = new ProductPriceTracker();

                productPriceTracker.setProduct(s);
                productPriceTracker.setPrice(s.getPrice());
                productPriceTracker.setProductMultiple(null);

                productPriceTrackerRepository.save(productPriceTracker);

            }


        }
        }


    }


    // ===============================================================
    // material cost traker and checker
    // ===============================================================
    @SneakyThrows
    @Scheduled(cron = "0 */60 * * * *")
    @Transactional
    public void materialCostTrakerAndChanger(){

        List<Materials> materials = materialRepository.getAllUsableMaterials();

        if(!materials.isEmpty()){

            for(var s :materials) {

                if(s.getMaterialUrl() == null){
                    continue;
                }

                Double newPrice = 0.0;
                List<PriceResult> items = scraper.scraper(s.getMaterialUrl());

                // if empty just dont touch anything
                if(items.isEmpty()){
                    return;
                }


                System.out.println(items);


                if(s.getVendorReference() != null && !s.getVendorReference().isEmpty()) {

                    System.out.println("111111111111111111111111111111111111111111111111111111111111111");

                    for (var check : items) {
                        if (check.getMultipleVendors().isEmpty()) {
                            System.out.println("Check normally");
                            if (check.getVendorName().equals(s.getVendorReference())) {
                                newPrice = check.getPrice();
                                break;
                            }
                        } else {

                            for (var multiVendor : check.getMultipleVendors()) {
                                System.out.println("Check inside multi");
                                if (multiVendor.getVendorName().equals(s.getVendorReference())) {
                                    System.out.println("FOUND");
                                    newPrice = multiVendor.getPrice();
                                    System.out.println(multiVendor.getPrice());
                                    break;
                                }
                            }

                        }
                    }
                }
                else {

                    System.out.println("22222222222222222222222222222222222222222222222222222222222222222222");


                    // sort so the cheapest is at the top
                    items.sort(Comparator.comparingDouble(PriceResult::getPrice));

                    // check if the current price is cheaper or higher than the DB new

                    PriceResult materialFromInternet;


                    try {
                        materialFromInternet = items.get(0); // get the cheapest one hopefully its always right one because user chosen the right one
                        newPrice = materialFromInternet.getPrice();
                    } catch (Exception e) {
                        break;
                    }
                }
                Double dbPrice = s.getUnitPrice();

                if(dbPrice.equals(newPrice)){

                    System.out.println(dbPrice);
                    System.out.println(newPrice);
                    System.out.println("PRICE THE SAME ");
                    System.out.println(items.get(0).getPrice());

                    continue;
                }
                else{

                    logic.addNewNotification(logic.extractMainImage(null,s.getImages()),
                            String.format("Material %s [%d id] price have changed",s.getMaterialName(),s.getId()),
                            String.format("Material old price - [%.2f] ",s.getUnitPrice()),String.format("new material price [%.2f]",newPrice),
                            NotificationTypes.PRICE,
                            s.getId(),
                            null,
                            s.getUser().getId());

                    Materials mat = materialRepository.findById(s.getId()).orElseThrow();
                    mat.setUnitPrice(newPrice);
                    materialRepository.save(mat);


                    logic.changeProductMaterialCosts(mat.getId());

                }



            }

        }



    }





    // ===============================================================
    // low material notification
    // ===============================================================
    @Scheduled(cron = "0 */100 * * * MON-FRI")
    @Transactional
    public void lowMaterialChecks(){



    }



    // ===============================================================
    // Timed maximize order thingy
    // ===============================================================

    @Scheduled(cron = "0 */60 * * * MON-FRI")
    @Transactional
    public void startTheMaximeOrder(){

        List<Long> users = userRepository.getIdsOfTheOrderProcessing(OrderProcessing.MAXIMIZE_ORDER.toString());



        if(users.isEmpty()){
            return;
        }

        for(var us : users){

            List<Orders> newOrders = orderRepository.getAllNewOrder(us);

            List<Materials> allMaterials = materialRepository.getAllMaterials(us);

            orderAcceptingModels.acceptOrdersAsManyAsPossible(newOrders,allMaterials);

        }
    }



    // ===============================================================
    // Timed recheck if possible to make orders that were marked as lack of supply
    // ===============================================================
    @Scheduled(cron = "0 */30 * * * *")
    @Transactional
    public void startLackOfSupply(){

        System.out.println("Check started");

        List<Long> users = userRepository.getIdsOfAdmins();



        if(users.isEmpty()){
            return;
        }

        for(var us : users){

            List<Orders> newOrders = orderRepository.getAllLackOfSupplyOrders(us);

            List<Materials> allMaterials = materialRepository.getAllMaterials(us);

            orderAcceptingModels.acceptOrdersAsManyAsPossible(newOrders,allMaterials);

        }
    }

}
