package com.BarbershopAppointmentBooking.mvc.repository;

import com.BarbershopAppointmentBooking.mvc.entity.PasswordResetToken;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

@Repository
public interface PasswordResetTokenRepository extends JpaRepository<PasswordResetToken, Long> {

    @EntityGraph(attributePaths = "account")
    Optional<PasswordResetToken> findByTokenHash(String tokenHash);

    /** Chống gửi dồn: đã có token tạo sau mốc này thì không gửi thêm. */
    boolean existsByAccountIdAndCreatedAtAfter(Long accountId, OffsetDateTime after);

    /** Vô hiệu mọi token còn mở của tài khoản (khi tạo token mới hoặc sau khi đổi mật khẩu). */
    @Modifying(flushAutomatically = true, clearAutomatically = false)
    @Query("""
            update PasswordResetToken t set t.usedAt = :now, t.updatedAt = :now
            where t.account.id = :accountId and t.usedAt is null
            """)
    int invalidateOpenTokens(@Param("accountId") Long accountId, @Param("now") OffsetDateTime now);
}
