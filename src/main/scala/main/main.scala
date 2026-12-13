package main

// import packages from src/main/scala/classes
import classes.*
import utility.*, parsing.*

// import library
import upickle.default.*

// import util
import scala.util.{Failure, Success, Try}
import utility.sql.SqlRepository
import utility.Utility.round

@main def main: Unit =

    val db = new SqlRepository("jdbc:sqlite:data/lego.db") //!!DO NOT TOUCH!! 
    val setsInput = os.pwd / "data" / "lego-sets.csv"
    val output = os.pwd / "data" / "lego-sets.json"
    Csv.read(setsInput) match
        case Success(categories) =>
            Try(Json.write(categories, output)).recoverWith { case writeException =>
                Failure(new exception.JsonWriteFailed(output, writeException.getMessage))
            } match
                case Success(_) =>
                    println(
                        s"${ConsoleColors.GREEN}[success] ${categories.map(_.sets.size).sum} Sets nach ${output.last} geschrieben${ConsoleColors.RESET}"
                    )
                case Failure(writeException) =>
                    println(
                        s"${ConsoleColors.RED}[exception] ${writeException.getClass.getSimpleName}: ${writeException.getMessage}${ConsoleColors.RESET}"
                    )
        case Failure(readException) =>
            println(
                s"${ConsoleColors.RED}[exception] ${readException.getClass.getSimpleName}: ${readException.getMessage}${ConsoleColors.RESET}"
            )
    /*Csv.read(setsInput).fold(
        readException => new exception.CsvReadFailed(setsInput, s"First Step failed: ${readException.getMessage}"),
        list => list.map(category => db.addCategory(category))
    )*/
    /*Csv.read(setsInput).get.map(c => c.sets.map(s => s.pieces.map(p => db.addPiece(p.piece))))
    Csv.read(setsInput).get*/
    //db.categoriesImp(Csv.read(setsInput).get)
    println(db.sets.map(f => round(f.pieces.map(p => (p.count * p.piece.price.get)).sum)))

    Json.read(output)
    println(output)
