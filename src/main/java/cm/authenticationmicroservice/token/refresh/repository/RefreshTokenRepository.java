package cm.authenticationmicroservice.token.refresh.repository;

import cm.authenticationmicroservice.token.refresh.model.RefreshToken;
import cm.authenticationmicroservice.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface RefreshTokenRepository extends JpaRepository<RefreshToken, Long> {
    Optional<RefreshToken> findByToken(String token);

    void deleteByExpiresAtBefore(LocalDateTime expiresAtBefore);

    List<RefreshToken> findByUser(User user);

    @Modifying
    @Transactional
    @Query("UPDATE RefreshToken rt SET rt.revoked = true WHERE rt.user.id = :userId AND rt.revoked = false ")
    void revokeAllUserTokens(@Param("userId") Long userId);
}
