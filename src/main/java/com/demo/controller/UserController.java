package com.demo.controller;

import com.demo.dto.Upi;
import com.demo.entity.User;
import com.demo.repository.UserRepository;
import com.demo.service.UserDetailsServiceImpl;
import com.demo.util.JwtUtil;
import io.jsonwebtoken.Claims;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Slf4j
@Controller
@RequestMapping("/api/users")
public class UserController {

    @Autowired
    private UserRepository userRepository;

    //even this will work this is the interface which is implemented by user details service impl, but we need to use the method which is defined
    // in user details service impl, so we need to autowire the user details service impl class
//    @Autowired
//    UserDetailsService userDetailsService;

    @Autowired
    UserDetailsServiceImpl userDetailsService;

    @Autowired
    JwtUtil jwtUtil;

    //remember before using security context holder,
    //authentication = new UsernamePasswordAuthenticationToken(
    //    username, //you have just set the user name in the authentication token, so you can retrieve it later using security context holder
    //    null,
    //    authorities
    //);

    //if you ever wanted  shortcut to get the current authenticated user, you can create a helper method like this
     //the below method will return the current authenticated user, you can use it in any controller method to get the current user details
//    @PostMapping("/upiID")
//    public ResponseEntity<?> createUpi(
//            @RequestHeader("Authorization") String authHeader
//    ) {
//
//        String token = authHeader.substring(7);
//
//        Claims claims = jwtUtil.parseClaims(token);
//
//        String email = claims.getSubject();
//
//        List<String> roles = claims.get("roles", List.class);
//
//        System.out.println(email);
//        System.out.println(roles);
//
//        return ResponseEntity.ok("Success");
//    }



    @GetMapping("/list")
    public ResponseEntity<List<User>> listAllUsers() {
        List<User> users = userRepository.findAll();
        return ResponseEntity.ok().body(users);
    }

    @GetMapping("/upi/{upiId}")
    public ResponseEntity<User> getUserByUpiId(@PathVariable String upiId) {
        return userRepository.findByUpiId(upiId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public ResponseEntity<?> searchUser(@RequestParam(required = false) String upiId, @RequestParam(required = false) String phoneNumber) {
        if (upiId == null && phoneNumber == null) {
            return ResponseEntity.badRequest().body("Please provide either upiId or phoneNumber");
        }

        User user = (User) userDetailsService.findByPhoneNumberOrUpiId(phoneNumber, upiId);
        return ResponseEntity.ok().body(user);
    }

    @PostMapping("/create/upiID")
    ResponseEntity<Upi> createUpi(@RequestBody Upi upi){
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = (User)userDetailsService.loadUserByUsername(username);
        if(userRepository.existsByUpiIdContaining(user.getUpiId())){;
            throw new IllegalArgumentException("User already has upi id");
        }

        //like i need id in sequence like 1,2,3... so i can use the user id as part of upi id
        UUID uuid = UUID.randomUUID();
        //set length of uuid to 8 characters
        String uuidStr = uuid.toString().substring(0, 3);

        //if upi id in null thn set default upi id as username@upi
        if(upi.getUpiID()==null){
                String defaultUpi=user.getUsername()+uuidStr+"@upi";
                user.setUpiId(defaultUpi);
                upi.setUpiID(defaultUpi);
        }
        else{
            user.setUpiId(upi.getUpiID());
        }

        if(upi.getOpeningBalance()!=0.0){
            user.setBalance(upi.getOpeningBalance());
        }
        else{
            user.setBalance(0.0);
        }

        if(upi.getUpiPin()<=2){
            throw new IllegalArgumentException("Upi pin must and should be 4 digit pin or 6 digit pin for better security");
        }
        user.setUpiPin(upi.getUpiPin());

        userRepository.save(user);


        return  ResponseEntity.ok().body(upi);

    }


    @PutMapping("/upiID/update/upiPinOnly")
    ResponseEntity<String> updateUpiPin(@RequestBody Upi upi){
        String username = SecurityContextHolder.getContext().getAuthentication().getName();
        User user = (User)userDetailsService.loadUserByUsername(username);


        if(!verifyUpi(upi.getOldUpipin())){
            throw new IllegalArgumentException("Invalid old upi pin");
        };

        //verify old pin,only then update to new pin
        if(!user.getUpiId().equalsIgnoreCase(upi.getUpiID())){
            throw new IllegalArgumentException("Upi id does not match with the user");
        }

        if(upi.getUpiPin()<=2){
            throw new IllegalArgumentException("Upi pin must and should be 4 digit pin or 6 digit pin for better security");
        }

        user.setUpiPin(upi.getUpiPin());

        userRepository.save(user);

        return ResponseEntity.ok().body("Upi pin updated successfully");
    }

    @PutMapping("/upiID/update/upiIdOnly")
    ResponseEntity<String> updateUpiid(@RequestBody Upi upi){
        String username = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
        User user = (User)userDetailsService.loadUserByUsername(username);

        log.info(SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString());
        //here you just upi pin to update upi id, so we can verify the upi pin before updating the upi id
        if(!verifyUpi(upi.getUpiPin())){
            throw new IllegalArgumentException("Invalid pin");
        };

        //verify old pin,only then update to new pin
        if(user.getUpiId().equalsIgnoreCase(upi.getUpiID())){
            throw new IllegalArgumentException("upi id is same as old upi id, please provide a different upi id to update");
        }



        user.setUpiId(upi.getUpiID());

        userRepository.save(user);

        return ResponseEntity.ok().body("Upi Id updated successfully");
    }






        public Boolean verifyUpi(Long upipin){

            String username = SecurityContextHolder.getContext().getAuthentication().getPrincipal().toString();
            User user = (User)userDetailsService.loadUserByUsername(username);
            if(!Objects.equals(user.getUpiPin(), upipin)){
                return false;
            }
            //if upi pin is correct then we can proceed with the transaction
            //we can return true or false based on the verification result

            return true;
        }




}
