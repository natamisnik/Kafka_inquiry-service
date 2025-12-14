package com.iprody.inquiry.service.domain;




import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.*;

import java.sql.Timestamp;
import java.util.UUID;

@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "inquiry")
@Setter
@Getter
@ToString
public
class Inquiry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID guid;

    @Column(name = "product_ref_id", nullable = false)
    private UUID productRefId;

    @Column(name = "manager_ref_id", nullable = false)
    private UUID managerRefId;

    @Column(name = "customer_ref_id", nullable = false)
    private UUID customerRefId;

    @Column(name = "source", nullable = false)
    private String source;

    @Column(name = "comment")
    private String comment;

    @Column(name = "status", nullable = false)
    @Enumerated(EnumType.STRING)
    private Status status;

    @Column(name = "note")
    private String note;

    @Column(name = "created_at", nullable = false)
    private Timestamp createdAt;

    @Column(name = "updated_at")
    private Timestamp updatedAt;


}
