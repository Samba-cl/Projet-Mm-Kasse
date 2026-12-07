# Après installation d'un JDK 21 contenant jpackage
mvn clean package
jpackage `
  --name EduManage `
  --input target `
  --main-jar edumanage-1.0.0.jar `
  --main-class com.edumanage.Main `
  --type exe `
  --dest installer
