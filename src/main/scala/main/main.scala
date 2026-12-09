import upickle.default.*

import scala.util.{Success, Failure, Try}

case class LegoSet(
    number: Int,
    category: String,
    pieces: Int
) derives ReadWriter

object Csv:
    def read(file: os.Path): Try[List[LegoSet]] =
        Try {
            val lines = os.read.lines(file)
            require(lines.nonEmpty, "CSV ist leer")

            val expectedHeader = "number,category,pieces"
            require(
                lines.head.trim == expectedHeader,
                s"expected CSV-Header: $expectedHeader"
            )

            lines
                .drop(1)
                .filter(_.trim.nonEmpty)
                .zipWithIndex
                .map { case (line, index) =>
                    line.split(",", -1) match
                        case Array(number, category, pieces) =>
                            LegoSet(
                                number.trim.toInt,
                                category.trim,
                                pieces.trim.toInt
                            )
                        case fields =>
                            throw IllegalArgumentException(
                                s"Zeile ${index + 2}: erwartet 3 Felder, erhalten ${fields.length}"
                            )
                }
                .toList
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
            Json.write(sets, output)
            println(s"${sets.length} Sets nach ${output.last} geschrieben")
        case Failure(error) =>
            println(s"CSV: ${error.getMessage}")
