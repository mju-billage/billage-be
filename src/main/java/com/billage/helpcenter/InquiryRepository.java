package com.billage.helpcenter;

import java.time.LocalDateTime;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface InquiryRepository extends JpaRepository<Inquiry, Long> {

	long countByUserIdAndCreatedAtAfter(Long userId, LocalDateTime after);

	/** 회원 탈퇴 시 문의 내용과 회신 이메일을 함께 지운다. */
	@Modifying(flushAutomatically = true, clearAutomatically = true)
	@Query("delete from Inquiry i where i.userId = :userId")
	void deleteByUserId(@Param("userId") Long userId);
}
