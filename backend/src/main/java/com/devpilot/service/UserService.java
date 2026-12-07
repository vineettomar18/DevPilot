package com.devpilot.service;

import com.devpilot.entity.User;
import com.devpilot.repository.UserRepository;
import com.nimbusds.jose.JWEEncrypter;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.encrypt.TextEncryptor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    public final UserRepository userRepository;
    public final TextEncryptor textEncryptor;


    @Transactional
    public User upsertFromGitHub(
            Map<String, Object> attributes,
            String accessToken,
            String scopes
    ) {
        // Extract GitHub user details
        Long githubId = Long.valueOf(
                String.valueOf(attributes.get("id"))
        );

        String login = String.valueOf(attributes.get("login"));

        String name = attributes.get("name") != null
                ? String.valueOf(attributes.get("name"))
                : login;

        String avatarUrl = attributes.get("avatar_url") != null
                ? String.valueOf(attributes.get("avatar_url"))
                : null;

        // Encrypt GitHub access token
        String encryptedToken = textEncryptor.encrypt(accessToken);

        // Find existing user or create a new one
        User user = userRepository.findByGithubId(githubId)
                .orElseGet(User::new);

        // Set user details
        user.setGithubId(githubId);
        user.setGithubUserName(login);
        user.setDisplayName(name);
        user.setAvatarUrl(avatarUrl);
        user.setAccessToken(encryptedToken);
        user.setTokenScope(scopes);

        // Save user in PostgreSQL
        return userRepository.save(user);
    }


    @Transactional(readOnly = true)
    public User requiredById(UUID id){
        return userRepository.findById(id).orElseThrow(() -> new IllegalArgumentException("User not found!"));
    }

    public String decryptAccessToken(User user){
        return textEncryptor.decrypt(user.getAccessToken());
    }

    public static Long toLong(Object value){
        if(value instanceof Number number){
            return number.longValue();
        }
        return Long.parseLong(String.valueOf(value));
    }
}
