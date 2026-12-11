package utility

import classes.*

import upickle.default.*

import scala.util.{Failure, Success, Try}

object Csv:
    def read(file: os.Path): Try[List[LegoSet]] =
        if !os.exists(file) then return Failure(new exception.InputFileNotFound(file))

        // Auslesen der CSV
        val lines = Try(os.read.lines(file))
            .recoverWith { case readError =>
                Failure(new exception.CsvReadFailed(file, readError.getMessage))
            }

        // Validierung und Umwandlung der gelesenen Zeilen
        lines.flatMap { csvLines =>
            Try {
                val expectedHeader = "number,category,pieces"
                if csvLines.isEmpty then throw new exception.EmptyCsvFile()
                if csvLines.head.trim != expectedHeader then
                    throw new exception.InvalidCsvHeader(csvLines.head.trim, expectedHeader)

                csvLines
                    .drop(1)
                    .zipWithIndex
                    .filter { case (line, _) => line.trim.nonEmpty }
                    .map { case (line, index) =>
                        val lineNumber = index + 2
                        line.split(",", -1) match
                            case Array(number, category, pieces) =>
                                val parsedNumber = number.trim.toIntOption.getOrElse(
                                    throw new exception.InvalidNumber(lineNumber, "number", number.trim)
                                )
                                val parsedPieces = pieces.trim.toIntOption.getOrElse(
                                    throw new exception.InvalidNumber(lineNumber, "pieces", pieces.trim)
                                )
                                LegoSet(parsedNumber, category.trim, parsedPieces)
                            case fields =>
                                throw new exception.InvalidCsvRow(
                                    lineNumber,
                                    s"expected 3 fields, recieved ${fields.length}"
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

    def sort(): List[LegoSet] = ??? // sort Json-file for some reason
