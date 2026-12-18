package edu.campus.shuxun.security;

import edu.campus.shuxun.entity.User;
import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {
  private final SecretKey key;
  private final long hours;

  public JwtService(
      @Value("${app.jwt-secret}") String secret, @Value("${app.token-hours}") long hours) {
    key = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    this.hours = hours;
  }

  public long lifetime() {
    return hours * 3600;
  }

  public String issue(User u) {
    Instant now = Instant.now();
    return Jwts.builder()
        .issuer("shuxun")
        .subject(u.getId().toString())
        .claim("ver", u.getTokenVersion())
        .issuedAt(Date.from(now))
        .expiration(Date.from(now.plusSeconds(lifetime())))
        .signWith(key)
        .compact();
  }

  public Claims parse(String token) {
    return Jwts.parser()
        .verifyWith(key)
        .requireIssuer("shuxun")
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}
