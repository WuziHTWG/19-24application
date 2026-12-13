package utility.parsing

// import packages
import classes.*
import utility.exception

// import util
import scala.collection.mutable
import scala.util.{Failure, Success, Try}

object Csv:
    def read(setsFile: os.Path): Try[List[Category]] =
        if !os.exists(setsFile) then return Failure(new exception.InputFileNotFound(setsFile))

        Try {
            // try reading the sets /data/lego-sets.csv
            val setLines = os.read.lines(setsFile)

            if setLines.head.trim.isEmpty then throw new exception.EmptyCsvFile()
            if setLines.head.trim != "setCategory,setNumber,setName,setPiecesFile" then
                throw new exception.InvalidCsvHeader(setLines.head.trim, "setCategory,setNumber,setName,setPiecesFile")

            val categories = mutable.LinkedHashMap.empty[String, mutable.ListBuffer[LegoSet]]
            val setNumbers = mutable.Set.empty[Int]

            rows(setLines).foreach { case (setLine, fields) =>
                fields match
                    case Array(setCategory, numberText, setName, setPiecesFile) =>
                        val number = numberText.toIntOption.getOrElse(
                            throw new exception.InvalidNumber(setLine, "number", numberText)
                        )
                        if setCategory.isEmpty || setName.isEmpty || setPiecesFile.isEmpty then
                            throw new exception.InvalidCsvRow(
                                setLine,
                                "setCategory, setName and setPiecesFile are required"
                            )
                        if !setNumbers.add(number) then
                            throw new exception.InvalidCsvRow(setLine, s"duplicate set number $number")

                        // try reading the pieces /data/lego-sets-pieceList/setNumber.csv
                        val pieceFile = setsFile / os.up / os.RelPath(setPiecesFile)
                        if !os.exists(pieceFile) then throw new exception.InputFileNotFound(pieceFile)

                        val pieceLines = os.read.lines(pieceFile)
                        if pieceLines.isEmpty then throw new exception.EmptyCsvFile()
                        if pieceLines.head.trim != "partNumber,price,color,count" then
                            throw new exception.InvalidCsvHeader(
                                pieceLines.head.trim,
                                "partNumber,price,color,count"
                            )

                        val pieces = rows(pieceLines).map { case (lineNumber, fields) =>
                            fields match
                                case Array(partNumberText, priceText, color, countText) =>
                                    val partNumber = partNumberText.toIntOption.getOrElse(
                                        throw new exception.InvalidNumber(
                                            lineNumber,
                                            "partNumber",
                                            partNumberText
                                        )
                                    )
                                    val price =
                                        if priceText.isEmpty then None
                                        else
                                            Some(
                                                priceText.toDoubleOption.getOrElse(
                                                    throw new exception.InvalidNumber(
                                                        lineNumber,
                                                        "price",
                                                        priceText
                                                    )
                                                )
                                            )
                                    val count = countText.toIntOption.getOrElse(
                                        throw new exception.InvalidNumber(lineNumber, "count", countText)
                                    )
                                    if color.isEmpty || count <= 0 then
                                        throw new exception.InvalidCsvRow(
                                            lineNumber,
                                            "color is required and count must be greater than zero"
                                        )
                                    LegoPieceCount(LegoPiece(partNumber, price, color), count)
                                case fields =>
                                    throw new exception.InvalidCsvRow(
                                        lineNumber,
                                        s"expected 4 fields, received ${fields.length}"
                                    )
                        }

                        categories.getOrElseUpdate(setCategory, mutable.ListBuffer.empty) +=
                            LegoSet(number, setName, pieces)
                    case fields =>
                        throw new exception.InvalidCsvRow(
                            setLine,
                            s"expected 4 fields, received ${fields.length}"
                        )
            }

            categories.toList.map { case (category, sets) => Category(category, sets.toList) }
        }

    private def rows(lines: Seq[String]): List[(Int, Array[String])] =
        lines
            .drop(1)
            .zipWithIndex
            .collect {
                case (line, index) if line.trim.nonEmpty =>
                    (index + 2, line.split(",", -1).map(_.trim))
            }
            .toList
