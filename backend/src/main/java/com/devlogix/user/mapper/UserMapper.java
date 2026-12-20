package com.devlogix.user.mapper;

import com.devlogix.user.domain.User;
import com.devlogix.user.dto.UserResponse;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Optional;

@Mapper
public interface UserMapper {

    @Select("SELECT id, email, password, nickname FROM users WHERE email = #{email}")
    Optional<User> findByEmail(String email);

    @Insert("INSERT INTO users (email, password, nickname) VALUES (#{email}, #{password}, #{nickname})")
    void insert(User user);

    @Select("SELECT id, email, nickname FROM users WHERE id = #{id}")
    Optional<UserResponse> findProfileById(Long id);
}
