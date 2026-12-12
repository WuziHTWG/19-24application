package utility.sql

import scalasql.*
import SqliteDialect.*
import utility.dataRepository
import classes.{Category, LegoPiece, LegoPieceCount, LegoSet}
import scala.util.{Failure, Success, Try}

class SqlRepository(url: String) extends dataRepository:
    private val ds = org.sqlite.SQLiteDataSource()
    ds.setUrl(url)
    private val client = DbClient.DataSource(ds, config = new Config {})
    client.transaction(db => Schema.ddl.foreach(db.updateRaw(_)))

    def categories: List[Category] = client.transaction { db =>
        val categoryRows = db.run(CategoryRow.select).toList
        val setRows = db.run(LegoSetRow.select).toList
        val countRows = db.run(LegoPieceCountRow.select).toList
        val pieceRows = db.run(LegoPieceRow.select).toList
        val setsById = toLegoSets(setRows, countRows, pieceRows)

        categoryRows.map { row =>
            val categorySets = setRows
                .filter(_.categoryId == row.id)
                .map(setRow => setsById(setRow.id))
            Category(row.category, categorySets)
        }
    }

    def sets: List[LegoSet] = client.transaction { db =>
        val setRows = db.run(LegoSetRow.select).toList
        val countRows = db.run(LegoPieceCountRow.select).toList
        val pieceRows = db.run(LegoPieceRow.select).toList
        val setsById = toLegoSets(setRows, countRows, pieceRows)
        setRows.map(row => setsById(row.id))
    }

    def pieces: List[LegoPiece] = client.transaction { db =>
        db.run(LegoPieceRow.select)
            .map(r => LegoPiece(r.partNumber, r.price, r.color))
            .toList
    }

    def addCategory(category: Category): Unit = client.transaction { db =>
        db.run(CategoryRow.insert.columns(_.category := category.category))
    }

    def addPiece(piece: LegoPiece): Unit = client.transaction { db =>
        db.run(
            LegoPieceRow.insert.columns(
                _.color := piece.color,
                _.partNumber := piece.partNumber,
                _.price := piece.price
            )
        )
    }

    def addSet(set: LegoSet, categoryId: Int): Unit = client.transaction { db =>
        db.run(LegoSetRow.insert.columns(_.number := set.number, _.name := set.name, _.categoryId := categoryId))
    }

    private def toLegoSets(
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
    override def piecesPerSet: Map[String, Int] = client.transaction { db =>
        db.run(
            LegoSetRow.select
                .join(LegoPieceCountRow)(_.id === _.setId)
                .groupBy { case (set, _) => set.name } { rows =>
                    rows.sumBy(_._2.count)
                }
        ).toMap
    }
    // experimental Funktion
    def expCatInput(in: Try[List[Category]]): Unit =
        in match
            case    Failure(ex) => throw ex
            case    Success(categories) => categories.foreach(addCategory)
        