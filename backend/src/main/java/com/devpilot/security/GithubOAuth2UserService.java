package com.devpilot.security;

import com.devpilot.entity.User;
import com.devpilot.service.UserService;
import lombok.RequiredArgsConstructor;

import org.springframework.security.oauth2.client.userinfo.DefaultOAuth2UserService;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserRequest;
import org.springframework.security.oauth2.client.userinfo.OAuth2UserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Service;

import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class GithubOAuth2UserService
        implements OAuth2UserService<OAuth2UserRequest, OAuth2User> {

    private final UserService userService;

    private final DefaultOAuth2UserService delegate =
            new DefaultOAuth2UserService();

    @Override
    public OAuth2User loadUser(OAuth2UserRequest userRequest)
            throws OAuth2AuthenticationException {

        // Fetch user profile from GitHub
        OAuth2User githubUser = delegate.loadUser(userRequest);

        // Get GitHub access token
        String accessToken = userRequest.getAccessToken()
                .getTokenValue();

        // Get OAuth2 scopes
        Set<String> grantedScopes =
                userRequest.getAccessToken().getScopes();

        String scopes = grantedScopes != null
                ? grantedScopes.stream().collect(Collectors.joining(","))
                : "read:user,repo";

        // Save or update GitHub user in database
        User user = userService.upsertFromGitHub(
                githubUser.getAttributes(),
                accessToken,
                scopes
        );

        // Return authenticated principal
        return new AppUserPrincipal(
                user,
                githubUser.getAttributes()
        );
    }
}
