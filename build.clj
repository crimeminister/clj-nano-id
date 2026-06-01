(ns build
  "Build scripts for the project using clojure.tools.build."
  (:require
   [clojure.tools.build.api :as b]))

(def lib
  'clj-nano-id/clj-nano-id)

(def version
  "0.1.0")

(def class-dir
  "target/classes")

(def basis
  (b/create-basis {:project "deps.edn"}))

(def jar-file
  (format "target/%s-%s.jar" (name lib) version))

(defn clean
  "Clean the build target directory."
  [_]
  (b/delete {:path "target"}))

(defn jar
  "Build the project's JAR file."
  [_]
  (b/write-pom {:class-dir class-dir
                :lib lib
                :version version
                :basis basis
                :src-dirs ["src"]})
  (b/copy-dir {:src-dirs ["src"]
               :target-dir class-dir})
  (b/jar {:class-dir class-dir
          :jar-file jar-file}))
