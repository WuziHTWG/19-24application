package utility.sql

import scalasql.*
import SqliteDialect.*

case class CategoryRow[T[_]](
    id: T[Int],
    category: T[String]
)
object CategoryRow extends Table[CategoryRow]

case class LegoSetRow[T[_]](
    id: T[Int],
    number: T[Int],
    name: T[String],
    categoryId: T[Int]
)
object LegoSetRow extends Table[LegoSetRow]

case class LegoPieceRow[T[_]](
    partNumber: T[Int],
    price: T[Option[Double]],
    color: T[String]
)
object LegoPieceRow extends Table[LegoPieceRow]

case class LegoPieceCountRow[T[_]](
    setId: T[Int],
    piecePartNumber: T[Int],
    count: T[Int]
)
object LegoPieceCountRow extends Table[LegoPieceCountRow]
