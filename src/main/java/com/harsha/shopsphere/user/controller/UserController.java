package com.harsha.shopsphere.user.controller;

import com.harsha.shopsphere.common.dto.PageResponse;
import com.harsha.shopsphere.user.dto.ChangeRoleRequest;
import com.harsha.shopsphere.user.dto.ChangeStatusRequest;
import com.harsha.shopsphere.user.dto.UserResponse;
import com.harsha.shopsphere.user.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.SortDefault;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    public PageResponse<UserResponse> getAll(@SortDefault(sort = {"createdAt" , "id"} , direction = Sort.Direction.DESC) Pageable pageable){
        return userService.getAll(pageable);
    }

    @GetMapping("/{id}")
    public UserResponse getUser(@PathVariable Long id) {
        return userService.getUser(id);
    }

    @PatchMapping("/{id}/role")
    public UserResponse changeRole(@PathVariable Long id , @Valid @RequestBody ChangeRoleRequest request) {
        return userService.changeRole(id , request.role());
    }

    @PatchMapping("/{id}/status")
    public UserResponse changeStatus(@PathVariable Long id , @Valid @RequestBody ChangeStatusRequest request) {
        return userService.changeStatus(id , request.active());
    }
}
