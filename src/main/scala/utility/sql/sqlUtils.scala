package utility.sql

import scalasql.*
import SqliteDialect.*
import classes.*
import legoSetConverter.toLegoSets
import utility.Utility.*
import scala.util.{Failure, Success, Try}
import utility.Exception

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
                .getOrElse(throw new NoSuchElementException(s"Set $setNumber wurde nicht gefunden"))
            val pieces = db.run(LegoPieceRow.select).toList.map(pieces => pieces.partNumber -> pieces).toMap
            val pieceCount = db.run(LegoPieceCountRow.select.filter(f => f.setId === setID.id)).toList

            val setPieces: List[LegoPieceCount] = pieceCount.map { countRow =>
                val pieceRow = pieces.getOrElse(
                    countRow.piecePartNumber,
                    throw new IllegalStateException(s"Teil ${countRow.piecePartNumber} wurde nicht gefunden")
                )
                LegoPieceCount(LegoPiece(pieceRow.partNumber, pieceRow.price, pieceRow.color), countRow.count)
            }
            setPieces
        }
