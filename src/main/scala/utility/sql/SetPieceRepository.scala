package utility.sql

import scalasql.*
import SqliteDialect.*
import classes.LegoSet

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
                throw new NoSuchElementException(s"Set ${set.number} wurde nicht gefunden")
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
