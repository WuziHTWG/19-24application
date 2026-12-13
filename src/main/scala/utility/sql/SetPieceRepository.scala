package utility.sql

// import packages
import classes.LegoSet
import utility.Exception

// import library
import scalasql.*
import SqliteDialect.*

private[sql] final class SetPieceRepository(client: DbClient):
    def addSetPieces(set: LegoSet): Unit = client.transaction { db =>
        val setId = db
            .run(
                LegoSetRow.select
                    .filter(_.number === set.number)
                    .map(_.id)
            )
            .headOption
            .getOrElse(
                throw new Exception.SetNotFound(set.number)
            )

        set.pieces.foreach { pieceCount =>
            val partNumber = pieceCount.piece.partNumber

            val alreadyLinked = db
                .run(
                    LegoPieceCountRow.select
                        .filter(_.setId === setId)
                        .filter(_.piecePartNumber === partNumber)
                        .map(_.count)
                )
                .headOption
                .nonEmpty

            if !alreadyLinked then
                db.run(
                    LegoPieceCountRow.insert.columns(
                        _.setId := setId,
                        _.piecePartNumber := partNumber,
                        _.count := pieceCount.count
                    )
                )
        }
    }
