type HandleMethods<Key = string, Args = unknown[]> = {
  [K in Key extends string ? Key : string]: (...args: Args extends Array<any> ? Args : Args[]) => void;
};

const { hasOwnProperty } = Object.prototype;

export default function useEventHandle<Key = string, Args = any>(handleMethods: HandleMethods<Key, Args>) {
  return function onEvent(key: Key, ...args: Args extends Array<any> ? Args : Args[]) {
    if (hasOwnProperty.call(handleMethods, <string>key)) {
      handleMethods[<keyof HandleMethods<Key, Args>>key](...args);
    }
  };
}
