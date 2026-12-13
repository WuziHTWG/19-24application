package utility

import classes.{Category}
import utility.sql.*

object ConsoleColors:
    // success
    val GREEN = "\u001B[32m"
    // error
    val RED = "\u001B[31m"
    // warning
    val YELLOW = "\u001B[33m"
    // debug
    val BLUE = "\u001B[34m"
    // reset
    val RESET = "\u001B[0m"

object exception:
    class InputFileNotFound(path: os.Path) extends IllegalArgumentException(s"$path")

    class EmptyCsvFile extends IllegalArgumentException("No content was found in file")

    class InvalidCsvHeader(fetched: String, expected: String)
        extends IllegalArgumentException(s"'$fetched' -> expected: '$expected'")

    class InvalidCsvRow(line: Int, reason: String) extends IllegalArgumentException(s"$line -> $reason")

    class InvalidNumber(line: Int, field: String, value: String)
        extends IllegalArgumentException(s"[row]: $line, [field]: '$field', [value]: '$value'")

    class CategoryNotFound(category: String)
        extends IllegalStateException(s"'${category}' wurde nach dem Anlegen nicht gefunden")

    class CsvReadFailed(path: os.Path, reason: String) extends RuntimeException(s"($path): $reason")

    class JsonWriteFailed(path: os.Path, reason: String) extends RuntimeException(s"($path): $reason")
