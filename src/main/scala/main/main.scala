package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*

// import library
import upickle.default.*

// import util
import scala.util.{Failure, Success, Try}

@main def main: Unit =
    val input = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    Csv.read(input) match
        case Success(sets) =>
            Try(Json.write(sets, output)).recoverWith { case writeException =>
                Failure(new exception.JsonWriteFailed(output, writeException.getMessage))
            } match
                case Success(_) =>
                    println(
                        s"${ConsoleColors.GREEN}[success] ${sets.length} Sets nach ${output.last} geschrieben${ConsoleColors.RESET}"
                    )
                case Failure(writeException) =>
                    println(
                        s"${ConsoleColors.RED}[exception] ${writeException.getClass.getSimpleName}: ${writeException.getMessage}${ConsoleColors.RESET}"
                    )
        case Failure(readException) =>
            println(
                s"${ConsoleColors.RED}[exception] ${readException.getClass.getSimpleName}: ${readException.getMessage}${ConsoleColors.RESET}"
            )

    Json.read(output)
    println(output)
