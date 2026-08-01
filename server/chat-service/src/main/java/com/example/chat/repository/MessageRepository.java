package com.example.chat.repository;

import com.example.chat.dto.MessageRowDto;
import com.example.chat.entity.Message;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface MessageRepository extends JpaRepository<Message, Long> {

    @Query("""
        select new com.example.chat.dto.MessageRowDto(
            m.id, m.type, m.senderId, m.content, m.voiceUrl, m.voiceDurationMs,
            m.voiceMime, m.voiceSize, m.createdAt, u.id, u.username, u.nickname)
        from Message m
        join User u on u.id = m.senderId
        where m.id < :beforeId
        order by m.id desc
    """)
    Page<MessageRowDto> findWithSender(@Param("beforeId") Long beforeId, Pageable pageable);
}
