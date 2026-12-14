package com.app.chatApp.service;

import java.util.Optional;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.app.chatApp.dto.UserDto;
import com.app.chatApp.repository.RegisteredUsersRepo;
import com.app.chatApp.vo.RegisteredUsers;

@Service
@SuppressWarnings("null")
public class UserService {

    private final RegisteredUsersRepo registeredUsersRepo;

    public UserService(RegisteredUsersRepo registeredUsersRepo) {
        this.registeredUsersRepo = registeredUsersRepo;
    }

    public UserDto getProfile(Long userId) {
        Optional<RegisteredUsers> user = registeredUsersRepo.findById(userId);
        if (user.isEmpty()) {
            return null;
        }
        UserDto userDto = new UserDto();
        userDto.setName(user.get().getName());
        userDto.setMblNo(user.get().getMblNo());
        userDto.setDob(user.get().getDob());
        userDto.setGender(user.get().getGender());
        userDto.setImgUrl(user.get().getImgUrl());
        return userDto;
    }

    public UserDto updateProfile(Long userId, UserDto updatedUser) {
        Optional<RegisteredUsers> userOpt = registeredUsersRepo.findById(userId);
        if (userOpt.isPresent()) {
            RegisteredUsers user = userOpt.get();
            if (updatedUser.getName() != null)
                user.setName(updatedUser.getName());
            if (updatedUser.getDob() != null)
                user.setDob(updatedUser.getDob());
            if (updatedUser.getGender() != null)
                user.setGender(updatedUser.getGender());
            if (updatedUser.getImgUrl() != null)
                user.setImgUrl(updatedUser.getImgUrl());

            registeredUsersRepo.save(user);
            return getProfile(userId);
        }
        return null;
    }

    public ResponseEntity<Optional<RegisteredUsers>> getNewUser(String mobNO) {
        Optional<RegisteredUsers> receiver = registeredUsersRepo.findUserByMblNo(mobNO);
        if (receiver.isPresent()) {
            return ResponseEntity.ok().body(receiver);
        } else {
            return ResponseEntity.ok(null);
        }
    }
}
