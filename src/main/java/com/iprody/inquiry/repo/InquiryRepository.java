package com.iprody.inquiry.repo;

import com.iprody.inquiry.service.domain.Inquiry;
import com.iprody.inquiry.service.domain.InquiryFilter;
import com.iprody.inquiry.service.domain.Status;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface InquiryRepository extends JpaRepository<Inquiry, UUID> {

    default Page<Inquiry> findInquiries(
            Pageable pageable, InquiryFilter filter) {
        return getInquiriesByFilter(
                pageable,
                filter.status(),
                filter.customer(),
                filter.manager(),
                filter.product());
    }

    @Query("""
             select i from Inquiry i
             where (:status is null or i.status = :#{#status})
            and (:managerId is null or i.managerRefId = :#{#managerId})
            and (:customerId is null or i.customerRefId = :#{#customerId})
            and (:productId is null or i.productRefId = :#{#productId})
            """)
    Page<Inquiry> getInquiriesByFilter(
            Pageable pageable,
            @Param("status") Status status,
            @Param("customerId") UUID customer,
            @Param("managerId") UUID manager,
            @Param("productId") UUID product);
}
