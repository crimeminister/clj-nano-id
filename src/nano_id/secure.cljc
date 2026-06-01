(ns nano-id.secure
  "The secure nano ID implementation."
  (:require
   [nano-id.alphabet :as alphabet])
  #?(:clj
     (:import
      (java.security SecureRandom))))

#?(:clj
   (set! *warn-on-reflection* true))

#?(:clj
   (defonce ^SecureRandom secure-random (SecureRandom.)))

#?(:jank
   (cpp/raw "#include <cmath>
#include <cstdint>
#include <random>

namespace nano_id_cpp {
  inline std::uint32_t next_secure_u32() {
    thread_local std::random_device rd;
    return rd();
  }
}"))

#?(:cljs
   (do
     (def ^:private pool-size-multiplier 128)
     (defonce ^:private pool-atom (atom nil))
     (defonce ^:private pool-offset (volatile! 0))

     (defn- fill-pool!
       "Fill the internal random byte pool."
       [bytes]
       (let [p @pool-atom]
         (if (or (nil? p) (< (alength p) bytes))
           (let [new-pool (js/Uint8Array. (* bytes pool-size-multiplier))
                 crypto-obj (cond
                              (exists? js/crypto) js/crypto
                              (exists? js/window) (or (.-crypto js/window) (.-msCrypto js/window))
                              :else nil)]
             (if crypto-obj
               (.getRandomValues crypto-obj new-pool)
               (let [node-crypto (try (js/eval "require(\"crypto\")") (catch js/Error _ nil))]
                 (if (and node-crypto (.-randomFillSync node-crypto))
                   (.randomFillSync node-crypto new-pool)
                   (dotimes [i (alength new-pool)]
                     (aset new-pool i (int (* (.random js/Math) 256)))))))
             (reset! pool-atom new-pool)
             (vreset! pool-offset 0))
           (when (> (+ @pool-offset bytes) (alength p))
             (let [crypto-obj (cond
                                (exists? js/crypto) js/crypto
                                (exists? js/window) (or (.-crypto js/window) (.-msCrypto js/window))
                                :else nil)]
               (if crypto-obj
                 (.getRandomValues crypto-obj p)
                 (let [node-crypto (try (js/eval "require(\"crypto\")") (catch js/Error _ nil))]
                   (if (and node-crypto (.-randomFillSync node-crypto))
                     (.randomFillSync node-crypto p)
                     (dotimes [i (alength p)]
                       (aset p i (int (* (.random js/Math) 256)))))))
               (vreset! pool-offset 0))))
         (vswap! pool-offset + bytes)))))

(defn random
  "Return the requested number of random bytes."
  [bytes]
  #?(:clj
     (let [bytes (int bytes)]
       (when (or (< bytes 0) (> bytes 1024))
         (throw (IllegalArgumentException. "Wrong ID size")))
       (let [arr (byte-array bytes)]
         (.nextBytes secure-random arr)
         arr))
     :cljs
     (let [bytes (int bytes)]
       (when (or (< bytes 0) (> bytes 1024))
         (throw (js/RangeError. "Wrong ID size")))
       (fill-pool! bytes)
       (let [p @pool-atom
             offset @pool-offset]
         (.subarray p (- offset bytes) offset)))
     :jank
     (let [bytes (int bytes)]
       (when (or (< bytes 0) (> bytes 1024))
         (throw (ex-info "Wrong ID size" {:size bytes})))
       (loop [remaining bytes
              acc (transient [])]
         (if (pos? remaining)
           (let [word (cpp/nano_id_cpp.next_secure_u32)
                 b0 (bit-and word 0xff)
                 b1 (bit-and (bit-shift-right word 8) 0xff)
                 b2 (bit-and (bit-shift-right word 16) 0xff)
                 b3 (bit-and (bit-shift-right word 24) 0xff)]
             (cond
               (>= remaining 4) (recur (- remaining 4) (-> acc (conj! b0) (conj! b1) (conj! b2) (conj! b3)))
               (= remaining 3) (recur 0 (-> acc (conj! b0) (conj! b1) (conj! b2)))
               (= remaining 2) (recur 0 (-> acc (conj! b0) (conj! b1)))
               :else (recur 0 (conj! acc b0))))
           (persistent! acc))))))

(defn- ceil-int [x]
  #?(:clj (int (Math/ceil (double x)))
     :cljs (.ceil js/Math x)
     :jank (int (cpp/std.ceil (double x)))))

(defn- bytes-length [bs]
  #?(:clj (alength ^bytes bs)
     :cljs (alength bs)
     :jank (count bs)))

(defn- unsigned-byte-at [bs i]
  #?(:clj (bit-and (aget ^bytes bs (int i)) 0xff)
     :cljs (aget bs i)
     :jank (bit-and (nth bs i) 0xff)))

(defn- char-at [s i]
  #?(:clj (.charAt ^String s (int i))
     :cljs (.charAt s i)
     :jank (nth s i)))

(defn- new-builder [#?(:clj size :default _size)]
  #?(:clj (StringBuilder. (int size))
     :default ""))

(defn- append-char [acc ch]
  #?(:clj (.append ^StringBuilder acc (char ch))
     :default (str acc ch)))

(defn- finish-builder [acc]
  #?(:clj (.toString ^StringBuilder acc)
     :default acc))

(defn- generate-id [alphabet size batch-size get-random byte->idx]
  (let [size (int size)]
    (if (zero? size)
      ""
      (loop [acc (new-builder size)
             remaining size
             bs (get-random batch-size)
             i (dec (bytes-length bs))]
        (if (neg? i)
          (let [new-bs (get-random batch-size)]
            (recur acc remaining new-bs (dec (bytes-length new-bs))))
          (if-let [idx (byte->idx (unsigned-byte-at bs i))]
            (let [acc (append-char acc (char-at alphabet idx))]
              (if (= remaining 1)
                (finish-builder acc)
                (recur acc (dec remaining) bs (dec i))))
            (recur acc remaining bs (dec i))))))))

(defn custom-random
  "Returns a generator function that produces nano IDs from a custom alphabet,
   default-size, and a custom random byte generator."
  [alphabet default-size get-random]
  (let [default-size (int default-size)
        alphabet-len (count alphabet)
        safe-byte-cutoff (- 256 (mod 256 alphabet-len))
        power-of-2? (= safe-byte-cutoff 256)
        step (when-not power-of-2?
               (ceil-int (/ (* 1.6 256.0 default-size) (double safe-byte-cutoff))))
        byte->idx (if power-of-2?
                    (let [mask (dec alphabet-len)]
                      (fn [b] (bit-and b mask)))
                    (fn [b]
                      (when (< b safe-byte-cutoff)
                        (mod b alphabet-len))))
        gen-fn (fn [size]
                 (let [batch-size (if power-of-2? size step)]
                   (generate-id alphabet size batch-size get-random byte->idx)))]
    (fn
      ([] (gen-fn default-size))
      ([size] (gen-fn size)))))

(defn custom-alphabet
  "Returns a nano ID generator that uses the supplied alphabet. If a size is
   provided, the generated IDs will be of that length. Otherwise, the default
   size of 21 is used."
  ([alphabet]
   (custom-alphabet alphabet 21))
  ([alphabet size]
   (custom-random alphabet size random)))

(defn nano-id
  "Return a nano ID of the requested length. If a length is not provided, a nano ID of default length will be returned."
  ([]
   (nano-id 21))
  ([size]
   #?(:clj
      (let [size (int size)]
        (when (or (< size 0) (> size 1024))
          (throw (IllegalArgumentException. "Wrong ID size")))
        (let [^bytes bs (random size)
              sb (StringBuilder. size)]
          (dotimes [i size]
            (let [b (bit-and (aget bs i) 0xff)
                  char-idx (bit-and b 63)]
              (.append sb (.charAt ^String alphabet/url-alphabet char-idx))))
          (.toString sb)))
      :cljs
      (let [size (int size)]
        (when (or (< size 0) (> size 1024))
          (throw (js/RangeError. "Wrong ID size")))
        (fill-pool! size)
        (let [p @pool-atom
              offset @pool-offset]
          (loop [i (- offset size)
                 id ""]
            (if (< i offset)
              (let [b (aget p i)
                    char-idx (bit-and b 63)]
                (recur (inc i) (str id (.charAt alphabet/url-alphabet char-idx))))
              id))))
      :jank
      (let [size (int size)]
        (when (or (< size 0) (> size 1024))
          (throw (ex-info "Wrong ID size" {:size size})))
        (apply str (map #(nth alphabet/url-alphabet (bit-and % 63)) (random size)))))))
