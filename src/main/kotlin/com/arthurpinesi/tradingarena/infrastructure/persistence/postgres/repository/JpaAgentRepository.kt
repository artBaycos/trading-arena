package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository

import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AgentEntity
import org.springframework.data.jpa.repository.JpaRepository
import java.util.UUID

interface JpaAgentRepository : JpaRepository<AgentEntity, UUID> {

    fun findByName(name: String): AgentEntity?
}