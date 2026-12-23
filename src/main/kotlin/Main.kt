import com.arthurpinesi.tradingarena.domain.Agent
import com.arthurpinesi.tradingarena.domain.Portfolio
import java.math.BigDecimal

fun main() {

    val kaori = Agent("Kaori")
    val muse = Agent("Muse")

    val portfolioKaori = Portfolio(kaori.id)
    val portfolioMuse = Portfolio(muse.id)

    println("=== TRADING ARENA ===")

    println("${kaori.name}: ${portfolioKaori.balance}")
    println("${muse.name}: ${portfolioMuse.balance}")
    portfolioKaori.debit(BigDecimal("250.00"))

    println("Kaori balance: ${portfolioKaori.balance}")
}

