package com.studybuddy.backend.repository;

import com.studybuddy.backend.entity.StudyResource;
import com.studybuddy.backend.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface StudyResourceRepository extends JpaRepository<StudyResource, Long> {

    List<StudyResource> findByUserOrderByUploadedAtDesc(User user);

    @Query("select r from StudyResource r where r.user = :user and "
         + "(lower(r.fileName) like lower(concat('%', :q, '%')) "
         + "or lower(r.subject) like lower(concat('%', :q, '%'))) "
         + "order by r.uploadedAt desc")
    List<StudyResource> search(@Param("user") User user, @Param("q") String q);
    
    long countByUser(User user);
}