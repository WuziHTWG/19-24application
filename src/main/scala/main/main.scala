package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*, sql.SqlRepository

// import library
import upickle.default.*

@main def main: Unit =

    val db = new SqlRepository("jdbc:sqlite:data/lego.db") // !!DO NOT TOUCH!!
    val setsInput = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    exception.handle(Csv.read(setsInput)) { categories =>
        exception.handle(Json.write(categories, output)) { _ =>
            println(
                s"${ConsoleColors.GREEN}[success] ${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben${ConsoleColors.RESET}"
            )
        }
    }

    /*Csv.read(setsInput).fold(
        readException => new exception.CsvReadFailed(setsInput, s"First Step failed: ${readException.getMessage}"),
        list => list.map(category => db.addCategory(category))
    )*/
    /*Csv.read(setsInput).get.map(c => c.sets.map(s => s.pieces.map(p => db.addPiece(p.piece))))
    Csv.read(setsInput).get*/
    // db.categoriesImp(Csv.read(setsInput).get)

    // println(db.categories)

    Json.read(output)
    println(output)
