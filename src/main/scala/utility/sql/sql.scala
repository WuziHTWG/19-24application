package utility.sql

import scalasql.*
import SqliteDialect.*

import utility.Exception
import utility.dataRepository

import classes.{Category, LegoPiece, LegoPieceCount, LegoSet}

import legoSetConverter.toLegoSets

class SqlRepository(url: String) extends dataRepository:

    private val ds = org.sqlite.SQLiteDataSource()
    ds.setUrl(url)
    private val client = DbClient.DataSource(ds, config = new Config {})
    private val setPieceRepository = new SetPieceRepository(client)
    private val sqlUtils = new SqlUtils(client)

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
            db.run(
                LegoSetRow.insert.columns(
                    _.number := set.number,
                    _.name := set.name,
                    _.categoryId := categoryId
                )
            )
        }
        setPieceRepository.addSetPieces(set)

    override def piecesPerSet: Map[String, Int] = client.transaction { db =>
        db.run(
            LegoSetRow.select
                .join(LegoPieceCountRow)(_.id === _.setId)
                .groupBy { case (set, _) => set.name } { rows =>
                    rows.sumBy(_._2.count)
                }
        ).toMap
    }

    // Util Funktionen ausgelagert nach sqlUtils

    def getCategoryNames: List[String] =
        sqlUtils.getCategoryNames

    def categoryId(categoryName: String): Option[Int] =
        sqlUtils.categoryId(categoryName)

    def getSetsOfCategory(categoryName: String): List[LegoSet] =
        sqlUtils.getSetsOfCategory(categoryName)

    def getPieceOfSet(setNumber: Int): List[LegoPieceCount] =
        sqlUtils.getPiecesOfSet(setNumber)

    def getPriceOfSet(setNumber: Int): Double =
        sqlUtils.getPriceOfSet(setNumber)

    def removeSet(setNumber: Int): Unit =
        sqlUtils.removeSet(setNumber)

    // Importer Funktion

    def categoriesImp(categories: List[Category]): Unit =
        Exception.tryTo {
            categories.foreach { category =>
                if categoryId(category.category).isEmpty then addCategory(category)

                val id = categoryId(category.category).getOrElse(
                    throw new Exception.CategoryNotFound(category.category)
                )

                category.sets.foreach { set =>
                    set.pieces.foreach { pieceCount =>
                        val partNumber = pieceCount.piece.partNumber

                        if !pieces.exists(_.partNumber == partNumber) then addPiece(pieceCount.piece)
                    }

                    if !sets.exists(_.number == set.number) then addSet(set, id)
                    setPieceRepository.addSetPieces(set)
                }
            }
        }
