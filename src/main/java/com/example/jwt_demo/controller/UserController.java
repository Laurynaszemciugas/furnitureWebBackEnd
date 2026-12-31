package com.example.jwt_demo.controller;

import com.example.jwt_demo.Common.ConvertImages;
import com.example.jwt_demo.Common.ErrorResponse;
import com.example.jwt_demo.DTOS.User.*;
import com.example.jwt_demo.Entity.User;
import com.example.jwt_demo.Entity.UserOrders;
import com.example.jwt_demo.Entity.UserSettings;
import com.example.jwt_demo.Enums.Role;
import com.example.jwt_demo.Enums.Warnings;
import com.example.jwt_demo.GlobalExseptions.Exseptions.ValidationException;
import com.example.jwt_demo.repository.UserOrderRepository;
import com.example.jwt_demo.repository.UserRepository;
import com.example.jwt_demo.security.CustomUserDetails;
import lombok.SneakyThrows;
import org.hibernate.event.spi.SaveOrUpdateEvent;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;


@RestController
@RequestMapping("/api/user")
public class UserController {


    @Autowired
    Common common;

    @Autowired
    UserRepository userRepository;

    @Autowired
    ConvertImages convertImages;

    @Autowired
    UserOrderRepository userOrderRepository;


    @GetMapping("/getProfileInfo")
    public ResponseEntity<ProfileInformation> getProfileInfo(){

        CustomUserDetails user = common.getUserData();


        return ResponseEntity.ok(userRepository.getProfileInfo(user.getId()));

    }

    @GetMapping("/getUserStuff")
    public ResponseEntity<User> getUserStuff(){

        CustomUserDetails user = common.getUserData();


        return ResponseEntity.ok(userRepository.findById(user.getId()).orElseThrow());

    }




    @SneakyThrows
    @PostMapping("/saveProfileInfo")
    public ResponseEntity<ErrorResponse> saveProfileInfo(@RequestBody User userData){

        CustomUserDetails user = common.getUserData();

        User existingUser = userRepository.findById(user.getId()).orElseThrow();

        existingUser.setPhoneNumber(userData.getPhoneNumber());
        existingUser.setBio(userData.getBio());

        System.out.println(userData.getAddress());

        existingUser.setAddress(userData.getAddress());



        existingUser.setImageUrl(convertImages.saveImage(userData.getImageData(), userData.getImageUrl()));
        existingUser.setImageData(null);



        userRepository.save(existingUser);


        return ResponseEntity.ok(new ErrorResponse("User settings updated",Warnings.OK));

    }


    @GetMapping("/getAccountOverview")
    public ResponseEntity<AccountOverview> getAccountOverview(){

        CustomUserDetails user = common.getUserData();


        return ResponseEntity.ok(userRepository.getAccountOverview(user.getId()));

    }

    @GetMapping("/getPersonalPrefrences")
    public ResponseEntity<PersonalPrefrences> getPersonalPrefrences(){

        CustomUserDetails user = common.getUserData();


        return ResponseEntity.ok(userRepository.getPersonalPrefrences(user.getId()));

    }

    @GetMapping("/getUserSettings")
    public ResponseEntity<UserSettings> getUserSettings(){


        UserSettings userSettings = new UserSettings();
        try {
            CustomUserDetails user = common.getUserData();
            userSettings = userRepository.getUserSettings(user.getId());

        } catch (RuntimeException e) {
            System.out.println("user not found can be because user tried to login into non existing user");
        }





        return ResponseEntity.ok(userSettings);

    }


    @GetMapping("/getUserRole")
    public ResponseEntity<Role> getUserRole(){


        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(user.getRole());

    }

    @PostMapping("/savePersonalPrefrences")
    public ResponseEntity<ErrorResponse> savePersonalPrefrences(@RequestBody User userData){

        CustomUserDetails user = common.getUserData();

        User existingUser = userRepository.findById(user.getId()).orElseThrow();

        UserSettings userSettings = existingUser.getUserSettingsList();

        userSettings.setLanguage(userData.getUserSettingsList().getLanguage());
        userSettings.setDateFormat(userData.getUserSettingsList().getDateFormat());
        userSettings.setReceiveGmail(userData.getUserSettingsList().isReceiveGmail());
        userSettings.setTimeZone(userData.getUserSettingsList().getTimeZone());
        userSettings.setPageStart(userData.getUserSettingsList().getPageStart());

        userRepository.save(existingUser);


        return ResponseEntity.ok(new ErrorResponse("Personal preferences updated",Warnings.OK));

    }

    @GetMapping("/getAppearance")
    public ResponseEntity<Appearance> getAppearance(){

        CustomUserDetails user = common.getUserData();

        return ResponseEntity.ok(userRepository.getAppearance(user.getId()));

    }


    @GetMapping("/saveTheme/{value}")
    public ResponseEntity<ErrorResponse> saveTheme(@PathVariable String value){

        CustomUserDetails user = common.getUserData();

        User user1 = userRepository.findById(user.getId()).orElseThrow();
        UserSettings userSettings = user1.getUserSettingsList();


//        if(!value.equals("Light") || !value.equals("Dark")){
//            return ResponseEntity.ok(new ErrorResponse("Fail",Warnings.ERROR));
//        }

        userSettings.setTheme(value);

        userRepository.save(user1);


        return ResponseEntity.ok(new ErrorResponse("Successfully changed theme",Warnings.OK));

    }

    @GetMapping("/saveAccent/{value}")
    public ResponseEntity<ErrorResponse> saveAccent(@PathVariable String value){

        CustomUserDetails user = common.getUserData();

        User user1 = userRepository.findById(user.getId()).orElseThrow();
        UserSettings userSettings = user1.getUserSettingsList();


//        if(value != "Light" || value != "Dark"){
//            return ResponseEntity.ok(new ErrorResponse("Fail",Warnings.ERROR));
//        }

        userSettings.setAccent(value);

        userRepository.save(user1);


        return ResponseEntity.ok(new ErrorResponse("Successfully changed accent",Warnings.OK));

    }

    @GetMapping("/saveSidebar/{value}")
    public ResponseEntity<ErrorResponse> saveSidebar (@PathVariable String value){

        CustomUserDetails user = common.getUserData();

        User user1 = userRepository.findById(user.getId()).orElseThrow();
        UserSettings userSettings = user1.getUserSettingsList();


//        if(value != "Large" || value != "Small"){
//            return ResponseEntity.ok(new ErrorResponse("Fail",Warnings.ERROR));
//        }

        userSettings.setSidebarSize(value);

        userRepository.save(user1);


        return ResponseEntity.ok(new ErrorResponse("Successfully changed sidebar",Warnings.OK));

    }



    @GetMapping("/userOrdersList")
    public ResponseEntity<List<OrdersOfUsers>> userOrdersList (){

        CustomUserDetails user = common.getUserData();


        return ResponseEntity.ok(userOrderRepository.userOrdersList(user.getId()));

    }





}
