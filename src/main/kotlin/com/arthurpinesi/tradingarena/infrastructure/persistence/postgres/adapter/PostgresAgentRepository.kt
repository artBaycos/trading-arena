package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.adapter

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.domain.Agent
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.entity.AgentEntity
import com.arthurpinesi.tradingarena.infrastructure.persistence.postgres.repository.JpaAgentRepository
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
@Profile("postgres")
class PostgresAgentRepository(
    private val repository: JpaAgentRepository
) : AgentRepository {

    override fun save(agent: Agent): Agent =
        repository.save(
            AgentEntity(
                id = agent.id,
                name = agent.name
            )
        ).toDomain()

    override fun findById(id: UUID): Agent? =
        repository.findById(id)
            .orElse(null)
            ?.toDomain()

    override fun findAll(): List<Agent> =
        repository.findAll().map { it.toDomain() }

    private fun AgentEntity.toDomain(): Agent =
        Agent(
            id = id,
            name = name
        )
}