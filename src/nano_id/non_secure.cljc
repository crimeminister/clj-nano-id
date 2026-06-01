(ns nano-id.non-secure
  "The non-secure implementation of nano ID."
  (:require
   [nano-id.alphabet :refer [url-alphabet]]))

#?(:clj
   (set! *warn-on-reflection* true))

(defn custom-alphabet
  "Returns a non-secure nano ID generator that uses the supplied alphabet. If a
   size is provided, the generated IDs will be of that length. Otherwise, the
   default size of 21 is used."
  ([alphabet]
   (custom-alphabet alphabet 21))
  ([alphabet default-size]
   (let [default-size (int default-size)
         alphabet-len (count alphabet)]
     (fn
       ([]
        #?(:clj
           (let [^String alphabet alphabet
                 sb (StringBuilder. default-size)]
             (dotimes [_ default-size]
               (.append sb (.charAt alphabet (int (* (Math/random) alphabet-len)))))
             (.toString sb))
           :cljs
           (loop [i (int default-size) id ""]
             (if (pos? i)
               (recur (dec i) (str id (.charAt alphabet (int (* (.random js/Math) alphabet-len)))))
               id))
           :jank
           (apply str (repeatedly default-size #(nth alphabet (rand-int alphabet-len))))))
       ([size]
        #?(:clj
           (let [^String alphabet alphabet
                 size (int size)
                 sb (StringBuilder. size)]
             (dotimes [_ size]
               (.append sb (.charAt alphabet (int (* (Math/random) alphabet-len)))))
             (.toString sb))
           :cljs
           (let [size (int size)]
             (loop [i size id ""]
               (if (pos? i)
                 (recur (dec i) (str id (.charAt alphabet (int (* (.random js/Math) alphabet-len)))))
                 id)))
           :jank
           (apply str (repeatedly (int size) #(nth alphabet (rand-int alphabet-len))))))))))

(defn nano-id
  "Return a non-secure nano ID of the requested length. If a length is not
   provided, a nano ID of default length will be returned."
  ([]
   (nano-id 21))
  ([size]
   #?(:clj
      (let [size (int size)
            sb (StringBuilder. size)]
        (dotimes [_ size]
          (.append sb (.charAt ^String url-alphabet (int (* (Math/random) 64)))))
        (.toString sb))
      :cljs
      (let [size (int size)]
        (loop [i size id ""]
          (if (pos? i)
            (recur (dec i) (str id (.charAt url-alphabet (int (* (.random js/Math) 64)))))
            id)))
      :jank
      (apply str (repeatedly (int size) #(nth url-alphabet (rand-int 64)))))))
