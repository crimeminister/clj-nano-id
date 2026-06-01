(ns nano-id.core
  "A nano ID implementation for Clojure and ClojureScript."
  {:author "Robert Medeiros"
   :email "robert@clojurist.ca"}
  (:require
   [nano-id.secure :as secure]))

(defn nano-id
  "Return a nano ID of the requested length. If a length is not provided, a nano ID of default length
  will be returned."
  ([]
   (secure/nano-id))
  ([size]
   (secure/nano-id size)))

(defn custom-alphabet
  "Returns a nano ID generator that uses the supplied alphabet. If a size is provided, the generated
  IDs will be of that length. Otherwise the default size is used."
  ([alphabet]
   (secure/custom-alphabet alphabet))
  ([alphabet size]
   (secure/custom-alphabet alphabet size)))
