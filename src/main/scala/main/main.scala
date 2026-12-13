package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*, sql.SqlRepository
import utility.Utility.round

@main def main: Unit =

    val db = new SqlRepository("jdbc:sqlite:data/lego.db") // !!DO NOT TOUCH!!
    val setsInput = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    // Data Base Creation, Takes 5 to 20 min
    // db.categoriesImp(Csv.read(setsInput).get)

    Exception.handle(Csv.read(setsInput)) { categories =>
        Exception.finalHandle(Json.write(categories, output)) { _ =>
            s"${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben"
        }
    }
    /*Csv.read(setsInput).fold(
        readException => new exception.CsvReadFailed(setsInput, s"First Step failed: ${readException.getMessage}"),
        list => list.map(category => db.addCategory(category))
    )*/
    /*Csv.read(setsInput).get.map(c => c.sets.map(s => s.pieces.map(p => db.addPiece(p.piece))))
    Csv.read(setsInput).get*/
    // println(db.sets.map(f => round(f.pieces.map(p => (p.count * p.piece.price.get)).sum)))
    println(db.getCategoryNames)
    // println(db.getCategoryNames.map(f => db.getSetsOfCategory(f).map(f => f.number).map(f => db.getPieceOfSet(f))).flatten.flatten)
    println(db.pieces.length)
    Exception.handle(Json.read(output))
    println(output)
