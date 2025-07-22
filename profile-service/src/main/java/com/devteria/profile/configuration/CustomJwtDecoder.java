package com.devteria.profile.configuration;

import com.nimbusds.jwt.SignedJWT;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;

import java.text.ParseException;

@Component
public class CustomJwtDecoder implements JwtDecoder {
    private NimbusJwtDecoder nimbusJwtDecoder = null;

    @Override
    public Jwt decode(String token) throws JwtException {
        SignedJWT signedJWT = null;
        try {
            signedJWT = SignedJWT.parse(token);

            return new Jwt(token, signedJWT.getJWTClaimsSet().getIssueTime().toInstant(),
                           signedJWT.getJWTClaimsSet().getExpirationTime().toInstant(),
                           signedJWT.getHeader().toJSONObject(),
                           signedJWT.getJWTClaimsSet().getClaims());
        } catch (ParseException e) {
            throw new JwtException("Invalid JWT token");
        }
    }
}
