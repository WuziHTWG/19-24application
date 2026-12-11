package utility

import classes.{LegoPiece, LegoSet, Category}

trait dataRepository:
    def categories: List[Category]
    def addCategory(category: Category): Unit
    def sets: List[LegoSet]
    def addSet(set: LegoSet): Unit
    def pieces: List[LegoPiece]
    def addPiece(piece: LegoPiece): Unit

    def category(category: String): Option[Category] = categories.find(_.category == category)
    def set(name: String): Option[LegoSet] = sets.find(_.name == name)
    def set(partNr: Int): Option[LegoPiece] = pieces.find(_.partNumber == partNr)
