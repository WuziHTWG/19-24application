package main

import upickle.default.*

import scala.util.{Failure, Success, Try}

case class LegoSet(
    number: Int,
    category: String,
    pieces: Int
) derives ReadWriter

object Csv:
    def read(file: os.Path): Try[List[LegoSet]] =
        if !os.exists(file) then return Failure(new error.InputFileNotFound(file))

        // Auslesen der CSV
        val lines = Try(os.read.lines(file))
            .recoverWith { case readError =>
                Failure(new error.CsvReadFailed(file, readError.getMessage))
            }

        // Validierung und Umwandlung der gelesenen Zeilen
        lines.flatMap { csvLines =>
            Try {
                val expectedHeader = "number,category,pieces"
                if csvLines.isEmpty then throw new error.EmptyCsvFile()
                if csvLines.head.trim != expectedHeader then throw new error.InvalidCsvHeader(expectedHeader)

                csvLines
                    .drop(1)
                    .zipWithIndex
                    .filter { case (line, _) => line.trim.nonEmpty }
                    .map { case (line, index) =>
                        val lineNumber = index + 2
                        line.split(",", -1) match
                            case Array(number, category, pieces) =>
                                val parsedNumber = number.trim.toIntOption.getOrElse(
                                    throw new error.InvalidNumber(lineNumber, "number", number.trim)
                                )
                                val parsedPieces = pieces.trim.toIntOption.getOrElse(
                                    throw new error.InvalidNumber(lineNumber, "pieces", pieces.trim)
                                )
                                LegoSet(parsedNumber, category.trim, parsedPieces)
                            case fields =>
                                throw new error.InvalidCsvRow(
                                    lineNumber,
                                    s"Erwartet 3 Felder, erhalten ${fields.length}"
                                )
                    }
                    .toList
            }
        }

object Json:
    def write(sets: List[LegoSet], file: os.Path): Unit =
        os.write.over(file, upickle.default.write(sets, indent = 2), createFolders = true)

    def read(file: os.Path): Try[List[LegoSet]] =
        Try(upickle.default.read[List[LegoSet]](os.read(file)))

@main def main: Unit =
    val input = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    Csv.read(input) match
        case Success(sets) =>
            Try(Json.write(sets, output)).recoverWith { case writeError =>
                Failure(new error.JsonWriteFailed(output, writeError.getMessage))
            } match
                case Success(_) =>
                    println(
                        s"${ConsoleColors.GREEN}[success] ${sets.length} Sets nach ${output.last} geschrieben${ConsoleColors.RESET}"
                    )
                case Failure(writeError) =>
                    println(
                        s"${ConsoleColors.RED}[error] ${writeError.getClass.getSimpleName}: ${writeError.getMessage}${ConsoleColors.RESET}"
                    )
        case Failure(readError) =>
            println(
                s"${ConsoleColors.RED}[error] ${readError.getClass.getSimpleName}: ${readError.getMessage}${ConsoleColors.RESET}"
            )
