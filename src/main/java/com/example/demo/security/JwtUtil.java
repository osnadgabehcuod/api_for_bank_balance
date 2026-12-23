package com.example.demo.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

@Component
public class JwtUtil {
//    private static final String SECRET = "CanadianBankingEnterpriseSecretKey2026";
//    private final SecretKey key = Keys.hmacShaKeyFor(SECRET.getBytes(StandardCharsets.UTF_8));
    private final SecretKey key;


    //Spring should read jwt.secret from application.properties before handing it over to this constructor
    public JwtUtil(@Value("${jwt.secret}") String secret){
        this.key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }


    // generate a valid token for 1 hour (3,600,000ms)
    public String generateToken(String username, String role){
        JwtBuilder builder = Jwts.builder();
        builder.subject(username);
        builder.claim("role", role);
        builder.issuedAt(new Date());
        builder.expiration(new Date(System.currentTimeMillis() + 3600000));
        builder.signWith(key);

        String token = builder.compact();
        return token;
    }

    //Extract username and verify the cryptographic signature
    public String validateAndGetUsername(String token){
        JwtParserBuilder parserBuilder = Jwts.parser(); //initialize a blank parser builder
        parserBuilder.verifyWith(key);//give it a secret key to verify signatures
        JwtParser parser = parserBuilder.build();//final parser object
        Jws<Claims> signedClaims = parser.parseSignedClaims(token);//unpack and verify token
        Claims payload = signedClaims.getPayload();// extract data body inside token

        String username = payload.getSubject();
        return username;
    }
}
