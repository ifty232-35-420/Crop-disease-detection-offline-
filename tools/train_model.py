import argparse
import pathlib
import random

import numpy as np
import tensorflow as tf
from PIL import Image


def parse_args():
    parser = argparse.ArgumentParser(
        description="Train a lightweight offline crop disease classifier and export TFLite assets."
    )
    parser.add_argument(
        "--data_dir",
        required=True,
        help="Dataset root containing train/ and val/ subfolders, or one folder per class.",
    )
    parser.add_argument(
        "--out_dir",
        default="app/src/main/assets",
        help="Directory that receives crop_disease_model.tflite and labels.txt.",
    )
    parser.add_argument("--epochs", type=int, default=15)
    parser.add_argument("--fine_tune_epochs", type=int, default=10)
    parser.add_argument("--fine_tune_layers", type=int, default=30)
    parser.add_argument("--batch_size", type=int, default=32)
    parser.add_argument("--image_size", type=int, default=224)
    parser.add_argument("--dropout", type=float, default=0.3)
    parser.add_argument("--label_smoothing", type=float, default=0.05)
    parser.add_argument("--seed", type=int, default=42)
    parser.add_argument("--model_name", default="crop_disease_model")
    parser.add_argument("--labels_name", default="labels.txt")
    parser.add_argument(
        "--quantization",
        choices=["int8", "float16", "float32"],
        default="int8",
        help="TFLite export precision.",
    )
    parser.add_argument(
        "--class_names",
        default=None,
        help="Optional comma-separated class order, e.g. not_crop,crop for the detector.",
    )
    return parser.parse_args()


def resolve_dirs(data_dir):
    root = pathlib.Path(data_dir)
    train_dir = root / "train"
    val_dir = root / "val"
    if train_dir.exists():
        return train_dir, val_dir if val_dir.exists() else None
    return root, None


def build_datasets(args, train_dir, val_dir):
    image_size = (args.image_size, args.image_size)
    requested = (
        [name.strip() for name in args.class_names.split(",") if name.strip()]
        if args.class_names
        else None
    )
    if val_dir is not None:
        train_ds = tf.keras.utils.image_dataset_from_directory(
            train_dir,
            image_size=image_size,
            batch_size=args.batch_size,
            label_mode="int",
            class_names=requested,
            seed=args.seed,
        )
        class_names = list(train_ds.class_names)
        val_ds = tf.keras.utils.image_dataset_from_directory(
            val_dir,
            image_size=image_size,
            batch_size=args.batch_size,
            label_mode="int",
            class_names=class_names,
            seed=args.seed,
        )
    else:
        train_ds = tf.keras.utils.image_dataset_from_directory(
            train_dir,
            validation_split=0.2,
            subset="training",
            image_size=image_size,
            batch_size=args.batch_size,
            label_mode="int",
            class_names=requested,
            seed=args.seed,
        )
        class_names = list(train_ds.class_names)
        val_ds = tf.keras.utils.image_dataset_from_directory(
            train_dir,
            validation_split=0.2,
            subset="validation",
            image_size=image_size,
            batch_size=args.batch_size,
            label_mode="int",
            class_names=class_names,
            seed=args.seed,
        )
    augmentation = tf.keras.Sequential(
        [
            tf.keras.layers.RandomFlip("horizontal_and_vertical"),
            tf.keras.layers.RandomRotation(0.1),
            tf.keras.layers.RandomZoom(0.1),
            tf.keras.layers.RandomTranslation(0.05, 0.05),
            tf.keras.layers.RandomContrast(0.1),
            tf.keras.layers.RandomBrightness(0.1),
        ]
    )
    autotune = tf.data.AUTOTUNE
    train_ds = train_ds.map(
        lambda images, labels: (
            tf.cast(augmentation(images, training=True), tf.float32),
            labels,
        ),
        num_parallel_calls=autotune,
    ).prefetch(autotune)
    val_ds = val_ds.map(
        lambda images, labels: (tf.cast(images, tf.float32), labels),
        num_parallel_calls=autotune,
    ).prefetch(autotune)
    return train_ds, val_ds, class_names


def compute_class_weights(train_dir, class_names):
    counts = np.array(
        [max(1, len(list((train_dir / name).glob("*.jpg")))) for name in class_names],
        dtype=np.float32,
    )
    total = counts.sum()
    weights = np.sqrt(total / (len(class_names) * counts))
    weights = np.clip(weights, 0.5, 3.0)
    return {index: float(weight) for index, weight in enumerate(weights)}


def make_loss(label_smoothing):
    if label_smoothing <= 0:
        return tf.keras.losses.SparseCategoricalCrossentropy()

    def loss(y_true, y_pred):
        num_classes = tf.shape(y_pred)[-1]
        y_true = tf.reshape(tf.cast(y_true, tf.int32), [-1])
        y_true = tf.one_hot(y_true, num_classes)
        y_true = y_true * (1.0 - label_smoothing) + label_smoothing / tf.cast(
            num_classes, tf.float32
        )
        return tf.keras.losses.categorical_crossentropy(y_true, y_pred)

    return loss


def build_model(num_classes, image_size, dropout):
    base = tf.keras.applications.MobileNetV3Small(
        input_shape=(image_size, image_size, 3),
        include_top=False,
        weights="imagenet",
        alpha=1.0,
        minimalistic=True,
        include_preprocessing=True,
    )
    base.trainable = False
    inputs = tf.keras.Input(shape=(image_size, image_size, 3))
    x = base(inputs, training=False)
    x = tf.keras.layers.GlobalAveragePooling2D()(x)
    x = tf.keras.layers.Dropout(dropout)(x)
    outputs = tf.keras.layers.Dense(num_classes, activation="softmax")(x)
    return tf.keras.Model(inputs, outputs), base


def make_callbacks():
    return [
        tf.keras.callbacks.EarlyStopping(
            monitor="val_accuracy",
            patience=4,
            restore_best_weights=True,
        ),
        tf.keras.callbacks.ReduceLROnPlateau(
            monitor="val_loss",
            patience=2,
            factor=0.3,
            min_lr=1e-6,
        ),
    ]


def representative_dataset(train_dir, class_names, image_size, count=300):
    per_class = max(1, count // len(class_names))
    files = []
    for name in class_names:
        files.extend(sorted((train_dir / name).glob("*.jpg"))[:per_class])
    random.Random(42).shuffle(files)
    for path in files[:count]:
        image = Image.open(path).convert("RGB").resize((image_size, image_size))
        array = np.asarray(image, dtype=np.float32)
        yield [array[np.newaxis, ...]]


def convert_model(model, train_dir, class_names, image_size, quantization):
    if quantization == "int8":
        converter = tf.lite.TFLiteConverter.from_keras_model(model)
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
        converter.representative_dataset = lambda: representative_dataset(
            train_dir, class_names, image_size
        )
        converter.target_spec.supported_ops = [tf.lite.OpsSet.TFLITE_BUILTINS_INT8]
        converter.inference_input_type = tf.uint8
        converter.inference_output_type = tf.float32
        try:
            model_bytes = converter.convert()
            return model_bytes, "int8"
        except Exception as error:
            print(f"int8 conversion failed, falling back to float16: {error}")
        quantization = "float16"
    if quantization == "float16":
        converter = tf.lite.TFLiteConverter.from_keras_model(model)
        converter.optimizations = [tf.lite.Optimize.DEFAULT]
        converter.target_spec.supported_types = [tf.float16]
        model_bytes = converter.convert()
        return model_bytes, "float16"
    converter = tf.lite.TFLiteConverter.from_keras_model(model)
    model_bytes = converter.convert()
    return model_bytes, "float32"


def dequantize(values, scale, zero_point):
    if scale == 0:
        return values.astype(np.float32)
    return (values.astype(np.float32) - zero_point) * scale


def evaluate_tflite(model_bytes, eval_dir, class_names, image_size, max_images=300):
    interpreter = tf.lite.Interpreter(model_content=model_bytes, num_threads=4)
    interpreter.allocate_tensors()
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    input_dtype = input_detail["dtype"]
    input_scale, input_zero = input_detail["quantization"]
    output_dtype = output_detail["dtype"]
    output_scale, output_zero = output_detail["quantization"]
    per_class = max(1, max_images // len(class_names))
    per_class_correct = [0] * len(class_names)
    per_class_total = [0] * len(class_names)
    correct = 0
    top5_correct = 0
    total = 0
    for class_index, class_name in enumerate(class_names):
        class_dir = eval_dir / class_name
        if not class_dir.exists():
            continue
        for path in sorted(class_dir.glob("*.jpg"))[:per_class]:
            image = Image.open(path).convert("RGB").resize((image_size, image_size))
            array = np.asarray(image, dtype=np.float32)
            if input_dtype == np.uint8:
                data = array.astype(np.uint8)[np.newaxis, ...]
            elif input_dtype == np.int8:
                data = np.clip(array / input_scale + input_zero, -128, 127).astype(np.int8)
                data = data[np.newaxis, ...]
            else:
                data = array[np.newaxis, ...]
            interpreter.set_tensor(input_detail["index"], data)
            interpreter.invoke()
            output = interpreter.get_tensor(output_detail["index"])[0]
            if output_dtype == np.int8 or output_dtype == np.uint8:
                output = dequantize(output, output_scale, output_zero)
            order = np.argsort(output)[::-1]
            prediction = int(order[0])
            correct += int(prediction == class_index)
            top5_correct += int(class_index in order[:5])
            per_class_correct[class_index] += int(prediction == class_index)
            per_class_total[class_index] += 1
            total += 1
    accuracy = correct / total if total else 0.0
    top5 = top5_correct / total if total else 0.0
    print("  per-class recall:")
    for index, name in enumerate(class_names):
        if per_class_total[index]:
            recall = per_class_correct[index] / per_class_total[index]
            print(f"    {name}: {recall:.4f} ({per_class_total[index]})")
    print(f"  top-5 accuracy: {top5:.4f}")
    return accuracy, total


def evaluate_detector_tflite(model_bytes, eval_dir, image_size, max_images=2000):
    interpreter = tf.lite.Interpreter(model_content=model_bytes, num_threads=4)
    interpreter.allocate_tensors()
    input_detail = interpreter.get_input_details()[0]
    output_detail = interpreter.get_output_details()[0]
    input_dtype = input_detail["dtype"]
    input_scale, input_zero = input_detail["quantization"]
    output_dtype = output_detail["dtype"]
    output_scale, output_zero = output_detail["quantization"]
    per_class = max(1, max_images // 2)
    crop_probabilities = []
    truths = []
    for class_name, true_crop in (("not_crop", False), ("crop", True)):
        class_dir = eval_dir / class_name
        if not class_dir.exists():
            continue
        for path in sorted(class_dir.glob("*.jpg"))[:per_class]:
            image = Image.open(path).convert("RGB").resize((image_size, image_size))
            array = np.asarray(image, dtype=np.float32)
            if input_dtype == np.uint8:
                data = array.astype(np.uint8)[np.newaxis, ...]
            elif input_dtype == np.int8:
                data = np.clip(array / input_scale + input_zero, -128, 127).astype(np.int8)
                data = data[np.newaxis, ...]
            else:
                data = array[np.newaxis, ...]
            interpreter.set_tensor(input_detail["index"], data)
            interpreter.invoke()
            output = interpreter.get_tensor(output_detail["index"])[0]
            if output_dtype == np.int8 or output_dtype == np.uint8:
                output = dequantize(output, output_scale, output_zero)
            output = np.asarray(output, dtype=np.float32)
            if output.min() < 0 or not (0.99 <= output.sum() <= 1.01):
                output = tf.nn.softmax(output).numpy()
            crop_probabilities.append(float(output[1]))
            truths.append(true_crop)
    print(f"  detector thresholds on {len(truths)} images:")
    for threshold in (0.5, 0.55, 0.6, 0.65, 0.7):
        tp = sum(1 for p, y in zip(crop_probabilities, truths) if y and p >= threshold)
        fn = sum(1 for p, y in zip(crop_probabilities, truths) if y and p < threshold)
        fp = sum(1 for p, y in zip(crop_probabilities, truths) if not y and p >= threshold)
        tn = sum(1 for p, y in zip(crop_probabilities, truths) if not y and p < threshold)
        accuracy = (tp + tn) / len(truths) if truths else 0.0
        fpr = fp / (fp + tn) if (fp + tn) else 0.0
        fnr = fn / (fn + tp) if (fn + tp) else 0.0
        print(
            f"    {threshold:.2f}: accuracy={accuracy:.4f} "
            f"false_crop={fpr:.4f} missed_crop={fnr:.4f}"
        )


def main():
    args = parse_args()
    tf.keras.utils.set_random_seed(args.seed)
    random.seed(args.seed)
    np.random.seed(args.seed)
    train_dir, val_dir = resolve_dirs(args.data_dir)
    train_ds, val_ds, class_names = build_datasets(args, train_dir, val_dir)
    print(f"classes: {len(class_names)}")
    print(f"class names: {class_names}")

    class_weights = compute_class_weights(train_dir, class_names)
    model, base = build_model(len(class_names), args.image_size, args.dropout)
    loss = make_loss(args.label_smoothing)
    model.compile(
        optimizer=tf.keras.optimizers.Adam(1e-3),
        loss=loss,
        metrics=["accuracy"],
    )
    model.fit(
        train_ds,
        validation_data=val_ds,
        epochs=args.epochs,
        class_weight=class_weights,
        callbacks=make_callbacks(),
    )

    if args.fine_tune_epochs > 0:
        base.trainable = True
        for layer in base.layers[: -args.fine_tune_layers]:
            layer.trainable = False
        for layer in base.layers:
            if isinstance(layer, tf.keras.layers.BatchNormalization):
                layer.trainable = False
        loss = make_loss(args.label_smoothing)
        model.compile(
            optimizer=tf.keras.optimizers.Adam(1e-5),
            loss=loss,
            metrics=["accuracy"],
        )
        model.fit(
            train_ds,
            validation_data=val_ds,
            epochs=args.fine_tune_epochs,
            class_weight=class_weights,
            callbacks=make_callbacks(),
        )

    loss, accuracy = model.evaluate(val_ds)
    print(f"Validation accuracy: {accuracy:.4f}")

    model_bytes, mode = convert_model(
        model, train_dir, class_names, args.image_size, args.quantization
    )
    tflite_accuracy, sample_count = evaluate_tflite(
        model_bytes, val_dir if val_dir is not None else train_dir, class_names, args.image_size
    )
    print(f"TFLite ({mode}) validation accuracy: {tflite_accuracy:.4f} on {sample_count} images")

    test_dir = pathlib.Path(args.data_dir) / "test"
    if test_dir.exists():
        test_accuracy, test_count = evaluate_tflite(
            model_bytes, test_dir, class_names, args.image_size, max_images=2000
        )
        print(f"TFLite held-out test accuracy: {test_accuracy:.4f} on {test_count} images")

    detector_eval_dir = test_dir if test_dir.exists() else (
        val_dir if val_dir is not None else train_dir
    )
    if len(class_names) == 2 and class_names == ["not_crop", "crop"]:
        evaluate_detector_tflite(model_bytes, detector_eval_dir, args.image_size)

    out_dir = pathlib.Path(args.out_dir)
    out_dir.mkdir(parents=True, exist_ok=True)
    model_filename = (
        args.model_name if args.model_name.endswith(".tflite") else f"{args.model_name}.tflite"
    )
    model_path = out_dir / model_filename
    labels_path = out_dir / args.labels_name
    model_path.write_bytes(model_bytes)
    labels_path.write_text("\n".join(class_names) + "\n", encoding="utf-8")
    print(f"Saved {model_path} ({len(model_bytes) / 1024 / 1024:.2f} MB)")
    print(f"Saved {labels_path}")


if __name__ == "__main__":
    main()
