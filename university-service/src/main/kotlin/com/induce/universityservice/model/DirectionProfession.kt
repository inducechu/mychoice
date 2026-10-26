package com.induce.universityservice.model

import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.GenerationType
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.Table
import jakarta.persistence.UniqueConstraint
import java.time.Instant

@Entity
@Table(
    name = "direction_professions",
    uniqueConstraints = [
        UniqueConstraint(columnNames = ["direction_id", "profession_id"])
    ]
)
class DirectionProfession(
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    val id: Long? = null,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "direction_id", nullable = false)
    val direction: Direction,

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "profession_id", nullable = false)
    val profession: Profession,

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 16)
    var relevance: Relevance,

    @Column(name = "updated_at", nullable = false)
    var updatedAt: Instant = Instant.now()
)
