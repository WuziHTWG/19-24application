package utility

// import scala.util
import scala.util.{Failure, Success, Try}

object ConsoleColors:
    // success
    val GREEN = "\u001B[32m"
    // error
    val RED = "\u001B[31m"
    // warning
    val YELLOW = "\u001B[33m"
    // debug
    val BLUE = "\u001B[34m"
    // reset => white
    val RESET = "\u001B[0m"

object Exception:
    // Formatierung für Exception Terminal Ausgabe
    private def formatExceptionForTerminal(exception: Throwable): String =
        s"${exception.getClass.getSimpleName}: ${exception.getMessage}"

    private def returnFailureToTerminal(exception: Throwable): Unit =
        println(s"${ConsoleColors.RED}[exception] ${formatExceptionForTerminal(exception)}${ConsoleColors.RESET}")

    private def returnSuccessToTerminal(message: String): Unit =
        println(s"${ConsoleColors.GREEN}[success] $message${ConsoleColors.RESET}")

    // Evaluate the expression safely and discard its value by default.
    def tryTo[A](result: => A): Unit = tryTo(result)(_ => ())

    def tryTo[A](result: => A)(onSuccess: A => Unit): Unit = Try(result) match
        case Success(value) => onSuccess(value)
        case Failure(exception) => returnFailureToTerminal(exception)

    def finalTryTo[A](result: => Try[A])(msg: A => String): Unit = Try(result).flatten match
        case Success(value) => returnSuccessToTerminal(msg(value))
        case Failure(exception) => returnFailureToTerminal(exception)

    // CSV input and files
    class InputFileNotFound(path: os.Path)
        extends IllegalArgumentException(s"$path")

    class CsvReadFailed(path: os.Path, reason: String)
        extends RuntimeException(s"($path): $reason")

    class EmptyCsvFile
        extends IllegalArgumentException("No content was found in file")

    // CSV structure and data
    class InvalidCsvHeader(fetched: String, expected: String)
        extends IllegalArgumentException(s"'$fetched' -> expected: '$expected'")

    class InvalidCsvRow(line: Int, reason: String)
        extends IllegalArgumentException(s"$line -> $reason")

    class InvalidNumber(line: Int, field: String, value: String)
        extends IllegalArgumentException(s"[row]: $line, [field]: '$field', [value]: '$value'")

    // Categories
    class CategoryNotFound(category: String)
        extends IllegalStateException(s"'$category' wurde nach dem Anlegen nicht gefunden")

    // JSON output and file
    class JsonWriteFailed(path: os.Path, reason: String)
        extends RuntimeException(s"($path): $reason")

    // SQL exceptions
    class SetNotFound(setNumber: Int)
        extends NoSuchElementException(s"Set $setNumber wurde nicht gefunden")

    class PieceNotFound(partNumber: Int)
        extends IllegalStateException(s"Teil $partNumber wurde nicht gefunden")
