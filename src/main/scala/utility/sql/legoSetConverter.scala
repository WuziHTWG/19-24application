package utility.sql

import scalasql.*
import SqliteDialect.*
import utility.dataRepository
import classes.{Category, LegoPiece, LegoPieceCount, LegoSet}
import scala.util.{Failure, Success, Try}

private[sql] object legoSetConverter:
        def toLegoSets(
            setRows: List[LegoSetRow[Sc]],
            countRows: List[LegoPieceCountRow[Sc]],
            pieceRows: List[LegoPieceRow[Sc]]
        ): Map[Int, LegoSet] =
            val piecesByPartNumber = pieceRows.map(row => row.partNumber -> row).toMap
            setRows.map { setRow =>
                val setPieces = countRows
                    .filter(_.setId == setRow.id)
                    .map { countRow =>
                        val pieceRow = piecesByPartNumber.getOrElse(
                            countRow.piecePartNumber,
                            throw new IllegalStateException(
                                s"No LEGO piece found for part number ${countRow.piecePartNumber}"
                            )
                        )
                        LegoPieceCount(
                            LegoPiece(pieceRow.partNumber, pieceRow.price, pieceRow.color),
                            countRow.count
                        )
                    }
                setRow.id -> LegoSet(setRow.number, setRow.name, setPieces)
            }.toMap