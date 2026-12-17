package com.clothesbrand.controller;

import com.clothesbrand.entity.User;
import com.clothesbrand.service.UserService;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequestMapping("/users")
public class UserController {

    private final UserService userService;

    // Constructor Injection
    public UserController(UserService userService) {
        this.userService = userService;
    }

    // Display all users
    @GetMapping
    public String listUsers(Model model) {
        model.addAttribute("users", userService.getAllUsers());
        return "users";
    }

    // Show Add User page
    @GetMapping("/new")
    public String showAddUserForm(Model model) {
        User user = new User();
        model.addAttribute("user", user);
        return "add-user";
    }

    // Save User
    @PostMapping("/save")
    public String saveUser(@ModelAttribute("user") User user) {
        userService.saveUser(user);
        return "redirect:/users";
    }

    // Show Edit User page
    @GetMapping("/edit/{id}")
    public String showEditUserForm(
            @PathVariable Long id,
            Model model) {

        User user = userService.getUserById(id);
        model.addAttribute("user", user);

        return "edit-user";
    }

    // Update User
    @PostMapping("/update/{id}")
    public String updateUser(
            @PathVariable Long id,
            @ModelAttribute("user") User user) {

        user.setId(id);
        userService.saveUser(user);

        return "redirect:/users";
    }

    // Delete User
    @GetMapping("/delete/{id}")
    public String deleteUser(@PathVariable Long id) {
        userService.deleteUser(id);
        return "redirect:/users";
    }
}
