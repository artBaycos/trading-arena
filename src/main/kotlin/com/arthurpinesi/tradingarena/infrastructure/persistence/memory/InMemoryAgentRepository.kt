package com.arthurpinesi.tradingarena.infrastructure.persistence.memory

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.domain.Agent
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

class InMemoryAgentRepository : AgentRepository {

    private val agents =
        ConcurrentHashMap<UUID, Agent>()

    override fun save(agent: Agent): Agent {
        agents[agent.id] = agent
        return agent
    }

    override fun findById(id: UUID): Agent? =
        agents[id]

    override fun findAll(): List<Agent> =
        agents.values.toList()
}