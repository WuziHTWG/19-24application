package utility.sql

import scalasql.*
import SqliteDialect.*
import utility.exception
import utility.dataRepository

import classes.{Category, LegoPiece, LegoPieceCount, LegoSet}
import scala.util.{Failure, Success, Try}
import legoSetConverter.toLegoSets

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
        val alreadyExists = db
            .run(
                LegoPieceRow.select
                    .filter(_.partNumber === piece.partNumber)
                    .map(_.partNumber)
            )
            .headOption
            .nonEmpty

        if !alreadyExists then
            db.run(
                LegoPieceRow.insert.columns(
                    _.partNumber := piece.partNumber,
                    _.price := piece.price,
                    _.color := piece.color
                )
            )
    }

    def addSet(set: LegoSet, categoryId: Int): Unit =
        client.transaction { db =>
            db.run(LegoSetRow.insert.columns(_.number := set.number, _.name := set.name, _.categoryId := categoryId))
        }

    override def piecesPerSet: Map[String, Int] = client.transaction { db =>
        db.run(
            LegoSetRow.select
                .join(LegoPieceCountRow)(_.id === _.setId)
                .groupBy { case (set, _) => set.name } { rows =>
                    rows.sumBy(_._2.count)
                }
        ).toMap
    }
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

    // experimental Funktionen

    def expCatInput(in: Try[List[Category]]): Unit =
        in match
            case Failure(ex)         => throw ex
            case Success(categories) => categories.foreach(addCategory)

    def categoriesImp(categories: List[Category]): Unit =
        exception.handle(Try {
            categories.foreach { category =>
                if categoryId(category.category).isEmpty then addCategory(category)

                val id = categoryId(category.category).getOrElse(
                    throw new exception.CategoryNotFound(category.category)
                )

                category.sets.foreach { set =>
                    set.pieces.foreach { pieceCount =>
                        val partNumber = pieceCount.piece.partNumber

                        if !pieces.exists(_.partNumber == partNumber) then addPiece(pieceCount.piece)
                    }

                    if !sets.exists(_.number == set.number) then addSet(set, id)
                }
            }
        }) { _ => () }
/*
object SqlRepository:
    def example(output: os.Path): Try[Unit] = Try {
        val db = new SqlRepository("jdbc:sqlite::memory:"):
            override def categoryId(categoryName: String): Option[Int] = None

        db.categoriesImp(List(Category("Testkategorie", Nil)))
        println(db.getSetsOfCategory("Technic").map(_.name))

        utility.parsing.Json.read(output).get
        println(output)
    }
 */
