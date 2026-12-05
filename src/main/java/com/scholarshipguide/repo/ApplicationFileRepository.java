package com.scholarshipguide.repo;

import com.scholarshipguide.model.ApplicationFile;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ApplicationFileRepository extends JpaRepository<ApplicationFile, Long> {

    interface Info {
        Long getId();

        Long getApplicationId();

        String getFileName();

        String getDocLabel();
    }

    @Query("select f.id as id, f.applicationId as applicationId, f.fileName as fileName, f.docLabel as docLabel "
            + "from ApplicationFile f where f.applicationId in :ids order by f.id")
    List<Info> info(@Param("ids") Collection<Long> ids);

    @Modifying
    @Query("delete from ApplicationFile f where f.applicationId = :id")
    void deleteForApplication(@Param("id") Long id);

    @Modifying
    @Query("delete from ApplicationFile f where f.applicationId in :ids")
    void deleteForApplications(@Param("ids") Collection<Long> ids);
}
