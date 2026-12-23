package utility.sql

// import packages
import classes.*
import utility.Utility.*
import utility.Exception

import legoSetConverter.toLegoSets

// import library
import scalasql.*
import SqliteDialect.*

private[sql] final class SqlUtils(client: DbClient):
    def getCategoryNames: List[String] =
        client.transaction { db =>
            db.run(CategoryRow.select).map(c => c.category).toList
        }

    def categoryId(categoryName: String): Option[Int] =
        client.transaction { db =>
            db.run(
                CategoryRow.select
                    .filter(_.category === categoryName)
                    .map(_.id)
            ).headOption
        }

    def getSetsOfCategory(categoryName: String): List[LegoSet] =
        val catId = categoryId(categoryName)
        client.transaction { db =>
            val set = db.run(LegoSetRow.select.filter(_.categoryId === catId)).toList
            val count = db.run(LegoPieceCountRow.select).toList
            val pieces = db.run(LegoPieceRow.select).toList
            val setPieceMap = toLegoSets(set, count, pieces)
            set.map(rows => setPieceMap(rows.id))
        }
    def getPiecesOfSet(setNumber: Int): List[LegoPieceCount] =
        client.transaction { db =>
            val setID = db
                .run(LegoSetRow.select.filter(f => f.number === setNumber))
                .headOption
                .getOrElse(throw new Exception.SetNotFound(setNumber))
            val pieces = db.run(LegoPieceRow.select).toList.map(pieces => pieces.partNumber -> pieces).toMap
            val pieceCount = db.run(LegoPieceCountRow.select.filter(f => f.setId === setID.id)).toList

            val setPieces: List[LegoPieceCount] = pieceCount.map { countRow =>
                val pieceRow =
                    pieces.getOrElse(
                        countRow.piecePartNumber,
                        throw new Exception.PieceNotFound(countRow.piecePartNumber)
                    )
                LegoPieceCount(LegoPiece(pieceRow.partNumber, pieceRow.price, pieceRow.color), countRow.count)
            }
            setPieces
        }
    def removeSet(setNumber: Int): Unit =
        client.transaction { db =>
            val set = db
                .run(LegoSetRow.select.filter(_.number === setNumber))
                .headOption
                .getOrElse(throw new Exception.SetNotFound(setNumber))

            db.run(LegoPieceCountRow.delete(_.setId === set.id))
            db.run(LegoSetRow.delete(_.id === set.id))
        }
    def getPriceOfSet(setNumber: Int): Double =
        client.transaction { db =>
            val piece = db.run(
                LegoSetRow.select
                    .filter(_.number === setNumber)
                    .join(LegoPieceCountRow)((a, b) => a.id === b.setId)
                    .join(LegoPieceRow)((a, c) => a._2.piecePartNumber === c.partNumber)
            )
            round(piece.map(f => f._2.count * f._3.price.get).sum)
        }
