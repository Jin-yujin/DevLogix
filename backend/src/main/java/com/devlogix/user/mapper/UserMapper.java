package com.devlogix.user.mapper;

import com.devlogix.user.domain.User;
import com.devlogix.user.dto.UserResponse;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.Optional;

@Mapper
public interface UserMapper {

    @Select("SELECT id, email, password, nickname, token_version AS tokenVersion FROM users WHERE email = #{email}")
    Optional<User> findByEmail(String email);

    @Select("SELECT token_version FROM users WHERE id = #{id}")
    Optional<Long> findTokenVersionById(Long id);

    @Insert("INSERT INTO users (email, password, nickname) VALUES (#{email}, #{password}, #{nickname})")
    void insert(User user);

    @Select("SELECT id, email, nickname, created_at AS createdAt FROM users WHERE id = #{id}")
    Optional<UserResponse> findProfileById(Long id);

    @Update("UPDATE users SET nickname = #{nickname}, updated_at = CURRENT_TIMESTAMP WHERE id = #{id}")
    int updateNickname(@Param("id") Long id, @Param("nickname") String nickname);

    @Select("SELECT id, email, password, nickname, token_version AS tokenVersion FROM users WHERE id = #{id}")
    Optional<User> findById(Long id);

    @Update("""
            UPDATE users
            SET password = #{password}, token_version = token_version + 1,
                updated_at = CURRENT_TIMESTAMP
            WHERE id = #{id}
            """)
    int updatePasswordAndIncrementTokenVersion(@Param("id") Long id, @Param("password") String password);
}
