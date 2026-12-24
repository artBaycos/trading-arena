package com.arthurpinesi.tradingarena.infrastructure.persistence.postgres

import com.arthurpinesi.tradingarena.application.port.out.AgentRepository
import com.arthurpinesi.tradingarena.domain.Agent
import jakarta.persistence.EntityManager
import org.springframework.beans.factory.annotation.Autowired
import java.util.UUID
import kotlin.test.*

class PostgresAgentRepositoryTest : PostgresIntegrationTest() {

    @Autowired
    private lateinit var repository: AgentRepository

    @Autowired
    private lateinit var entityManager: EntityManager

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    @Test
    fun `should persist an agent`() {

        val agent = Agent(name = "Test Agent")

        val saved = repository.save(agent)

        flushAndClear()

        assertEquals(agent.id, saved.id)
        assertEquals(agent.name, saved.name)

        assertEquals(
            agent,
            repository.findById(agent.id)
        )
    }

    @Test
    fun `should find agent by id`() {

        val agent = repository.save(
            Agent(name = "Test Agent")
        )

        flushAndClear()

        val found = repository.findById(agent.id)

        assertNotNull(found)
        assertEquals(agent.id, found.id)
        assertEquals(agent.name, found.name)
    }

    @Test
    fun `should return null when agent does not exist`() {

        val found = repository.findById(
            UUID.randomUUID()
        )

        assertNull(found)
    }

    @Test
    fun `should find all agents`() {

        val first = repository.save(
            Agent(name = "Test Agent One")
        )

        val second = repository.save(
            Agent(name = "Test Agent Two")
        )

        flushAndClear()

        val agents = repository.findAll()

        assertTrue(agents.any { it.id == first.id })
        assertTrue(agents.any { it.id == second.id })
    }

    @Test
    fun `should update an existing agent`() {

        val agent = repository.save(
            Agent(name = "Original Name")
        )

        flushAndClear()

        repository.save(
            agent.copy(name = "Updated Name")
        )

        flushAndClear()

        val updated = repository.findById(agent.id)

        assertNotNull(updated)
        assertEquals("Updated Name", updated.name)
        assertEquals(agent.id, updated.id)
    }

    @Test
    fun `should reject duplicated agent names`() {

        repository.save(
            Agent(name = "Duplicated Agent")
        )

        flushAndClear()

        assertFailsWith<jakarta.persistence.PersistenceException> {

            repository.save(
                Agent(name = "Duplicated Agent")
            )

            entityManager.flush()
        }
    }
}