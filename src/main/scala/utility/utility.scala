package utility

// import packages
import classes.*
import BigDecimal.*

object Utility:

    // Unclear if working or needed
    def amountOfSets(c: Category): Int =
        return c.sets.length

    def round(num: Double): Double =
        BigDecimal(num).setScale(3, BigDecimal.RoundingMode.HALF_UP).toDouble
