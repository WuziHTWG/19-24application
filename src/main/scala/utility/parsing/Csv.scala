package utility.parsing

// import packages
import classes.*
import utility.Exception

// import util
import scala.collection.mutable
import scala.util.{Failure, Success, Try}

object Csv:
    def read(setsFile: os.Path): Try[List[Category]] =
        // checking whether file is existent or not
        if !os.exists(setsFile) then return Failure(new Exception.InputFileNotFound(setsFile))

        Try {
            val expectedHeaderForSet = "setCategory,setNumber,setName,setPiecesFile"
            // try reading the sets /data/lego-sets.csv
            val setLines = Try(os.read.lines(setsFile)).recover { case e =>
                throw new Exception.CsvReadFailed(setsFile, e.getMessage)
            }.get

            if setLines.head.trim.isEmpty then throw new Exception.EmptyCsvFile(setsFile.last)
            if setLines.head.trim != expectedHeaderForSet then
                throw new Exception.InvalidCsvHeader(setLines.head.trim, expectedHeaderForSet)

            val categories = mutable.LinkedHashMap.empty[String, mutable.ListBuffer[LegoSet]]
            val setNumbers = mutable.Set.empty[Int]

            rows(setLines).foreach { case (setLine, fields) =>
                fields match
                    case Array(setCategory, numberText, setName, setPiecesFile) =>
                        val number = numberText.toIntOption.getOrElse(
                            throw new Exception.InvalidNumber(setLine, "number", numberText)
                        )
                        if setCategory.isEmpty || setName.isEmpty || setPiecesFile.isEmpty then
                            throw new Exception.InvalidCsvRow(
                                setLine,
                                "setCategory, setName and setPiecesFile are required"
                            )
                        if !setNumbers.add(number) then
                            throw new Exception.InvalidCsvRow(setLine, s"duplicate set number $number")

                        // checking whether file is existent or not
                        val pieceFile = setsFile / os.up / os.RelPath(setPiecesFile)
                        if !os.exists(pieceFile) then throw new Exception.InputFileNotFound(pieceFile)

                        val expectedHeaderForPiece = "partNumber,price,color,count"
                        // try reading the pieces /data/lego-sets-pieceList/setNumber.csv
                        val pieceLines = Try(os.read.lines(pieceFile)).recover { case e =>
                            throw new Exception.CsvReadFailed(pieceFile, e.getMessage)
                        }.get

                        if pieceLines.isEmpty then throw new Exception.EmptyCsvFile(pieceFile.last)
                        if pieceLines.head.trim != expectedHeaderForPiece then
                            throw new Exception.InvalidCsvHeader(
                                pieceLines.head.trim,
                                expectedHeaderForPiece
                            )

                        val pieces = rows(pieceLines).map { case (lineNumber, fields) =>
                            fields match
                                case Array(partNumberText, priceText, color, countText) =>
                                    val partNumber = partNumberText.toIntOption.getOrElse(
                                        throw new Exception.InvalidNumber(
                                            lineNumber,
                                            "partNumber",
                                            partNumberText
                                        )
                                    )
                                    val price = Option.when(priceText.nonEmpty) {
                                        priceText.toDoubleOption.getOrElse(
                                            throw new Exception.InvalidNumber(lineNumber, "price", priceText)
                                        )
                                    }
                                    if color.isEmpty then throw new Exception.InvalidCsvRow(lineNumber, "color is required")
                                    val count = countText.toIntOption.getOrElse(
                                        throw new Exception.InvalidNumber(lineNumber, "count", countText)
                                    ) match
                                        case n if n > 0 => n
                                        case _          =>
                                            throw new Exception.InvalidCsvRow(lineNumber, "count must be greater than zero")
                                    LegoPieceCount(LegoPiece(partNumber, price, color), count)
                                case fields =>
                                    throw new Exception.InvalidCsvRow(
                                        lineNumber,
                                        s"expected 4 fields, received ${fields.length}"
                                    )
                        }

                        categories.getOrElseUpdate(setCategory, mutable.ListBuffer.empty) +=
                            LegoSet(number, setName, pieces)
                    case fields =>
                        throw new Exception.InvalidCsvRow(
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
                    (index + 2, parseRow(line))
            }
            .toList

    private def parseRow(line: String): Array[String] =
        val fields = mutable.ListBuffer.empty[String]
        val field = new StringBuilder
        var inQuotes = false
        var index = 0

        while index < line.length do
            val char = line.charAt(index)
            if char == '"' then
                if inQuotes && index + 1 < line.length && line.charAt(index + 1) == '"' then
                    field.append('"')
                    index += 1
                else inQuotes = !inQuotes
            else if char == ',' && !inQuotes then
                fields += field.toString.trim
                field.clear()
            else field.append(char)
            index += 1

        fields += field.toString.trim
        fields.toArray
