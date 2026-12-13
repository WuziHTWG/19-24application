package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*, sql.SqlRepository

@main def main: Unit =

    val db = new SqlRepository("jdbc:sqlite:data/lego.db") // !!DO NOT TOUCH!!
    val setsInput = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"

    Exception.handle(Csv.read(setsInput)) { categories =>
        Exception.finalHandle(Json.write(categories, output)) { _ =>
            s"${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben"
        }
    }

    Exception.handle(Json.read(output))
    println(output)
