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
        exception.finalHandle(Json.write(categories, output)) { _ =>
            s"${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben"
        }
    }

    Json.read(output)
    println(output)
